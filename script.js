const canvas = document.getElementById("smileyCanvas");
const ctx = canvas.getContext("2d");

// Face properties
let faceX = 200, faceY = 200, faceDiameter = 200;
let velocityY = 0; // Vertical velocity for gravity effect
let gravity = false; // Gravity toggle

// Animation variables
let smileAngle = 0.0, rainbowMode = false, hue = 0.0;

// Dragging variables
let dragging = false, dragOffsetX = 0, dragOffsetY = 0;

// UI Elements
const rainbowBtn = document.getElementById("rainbowBtn");
const gravityBtn = document.getElementById("gravityBtn");
const sizeSlider = document.getElementById("sizeSlider");

// Toggle rainbow mode
rainbowBtn.addEventListener("click", () => {
    rainbowMode = !rainbowMode;
});

// Toggle gravity
gravityBtn.addEventListener("click", () => {
    gravity = !gravity;
    if (!gravity) velocityY = 0; // Reset velocity when gravity is turned off
});

// Adjust face size
sizeSlider.addEventListener("input", (e) => {
    faceDiameter = Number(e.target.value);
});

// Mouse events for dragging
canvas.addEventListener("mousedown", (e) => {
    const { x, y } = getMousePos(e);
    const dx = x - (faceX + faceDiameter / 2);
    const dy = y - (faceY + faceDiameter / 2);
    if (Math.sqrt(dx * dx + dy * dy) <= faceDiameter / 2) {
        dragging = true;
        dragOffsetX = x - faceX;
        dragOffsetY = y - faceY;
        velocityY = 0; // Stop movement when dragging
    }
});

canvas.addEventListener("mousemove", (e) => {
    if (dragging) {
        const { x, y } = getMousePos(e);
        faceX = Math.min(canvas.width - faceDiameter, Math.max(0, x - dragOffsetX));
        faceY = Math.min(canvas.height - faceDiameter, Math.max(0, y - dragOffsetY));
    }
});

canvas.addEventListener("mouseup", () => (dragging = false));
canvas.addEventListener("mouseleave", () => (dragging = false));

/**
 * Get mouse position relative to canvas
 */
function getMousePos(evt) {
    const rect = canvas.getBoundingClientRect();
    return {
        x: evt.clientX - rect.left,
        y: evt.clientY - rect.top,
    };
}

/**
 * Updates the smiley face's position and prevents it from leaving the canvas.
 */
function updatePhysics() {
    if (gravity && !dragging) {
        velocityY += 0.5; // Simulate gravity
        faceY += velocityY;

        // Bounce when hitting the bottom
        if (faceY + faceDiameter >= canvas.height) {
            faceY = canvas.height - faceDiameter;
            velocityY *= -0.7; // Reverse direction with energy loss
        }
    }
}

/**
 * Draws the smiley face on the canvas
 */
function drawSmiley() {
    ctx.clearRect(0, 0, canvas.width, canvas.height);

    // Make the canvas background slightly transparent
    ctx.fillStyle = "rgba(255, 255, 255, 0.7)";
    ctx.fillRect(0, 0, canvas.width, canvas.height);
    
    const centerX = faceX + faceDiameter / 2;
    const centerY = faceY + faceDiameter / 2;

    // Ensure the face stays inside the box
    faceX = Math.max(0, Math.min(canvas.width - faceDiameter, faceX));
    faceY = Math.max(0, Math.min(canvas.height - faceDiameter, faceY));

    // Create a radial gradient for the face color
    const centerColor = rainbowMode ? `hsl(${Math.floor(hue * 360)}, 100%, 50%)` : "#FFEB3B";
    const edgeColor = rainbowMode ? `hsl(${Math.floor(hue * 360)}, 100%, 30%)` : "#FBC02D";
    const gradient = ctx.createRadialGradient(centerX, centerY, faceDiameter * 0.1, centerX, centerY, faceDiameter / 2);
    gradient.addColorStop(0, centerColor);
    gradient.addColorStop(1, edgeColor);

    // Draw face
    ctx.fillStyle = gradient;
    ctx.beginPath();
    ctx.arc(centerX, centerY, faceDiameter / 2, 0, Math.PI * 2);
    ctx.fill();
    ctx.lineWidth = 2;
    ctx.strokeStyle = "#888";
    ctx.stroke();

    // Draw eyes
    ctx.fillStyle = "black";
    const eyeDiameter = faceDiameter / 10;
    const eyeOffsetX = faceDiameter / 3;
    const eyeY = faceY + faceDiameter / 3;

    ctx.beginPath();
    ctx.arc(faceX + eyeOffsetX, eyeY, eyeDiameter / 2, 0, Math.PI * 2);
    ctx.fill();

    ctx.beginPath();
    ctx.arc(faceX + faceDiameter - eyeOffsetX, eyeY, eyeDiameter / 2, 0, Math.PI * 2);
    ctx.fill();

    // Draw smile (fixed)
    ctx.lineWidth = 4;
    ctx.strokeStyle = "black";
    const smileWidth = faceDiameter / 2;
    const smileHeight = faceDiameter / 5;
    
    ctx.beginPath();
    ctx.arc(centerX, centerY + smileHeight / 2, smileWidth / 2, 0.1 * Math.PI, 0.9 * Math.PI);
    ctx.stroke();
}

/**
 * Animation loop to update gravity and effects
 */
function animate() {
    updatePhysics();
    smileAngle += 0.05;
    if (rainbowMode) {
        hue += 0.005;
        if (hue > 1) hue = 0;
    }
    drawSmiley();
    requestAnimationFrame(animate);
}

// Start animation
animate();
