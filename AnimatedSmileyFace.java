import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Random;

public class AnimatedSmileyFace extends JPanel implements MouseListener, MouseMotionListener {
// Constants
private static final int INITIAL_X = 200;
private static final int INITIAL_Y = 150;
private static final int INITIAL_DIAMETER = 250;
private static final int MIN_DIAMETER = 100;
private static final int RESIZE_TOLERANCE = 15;
private static final int MAX_TRAIL_POINTS = 20;
private static final double GRAVITY = 0.5;
private static final double BOUNCE_DAMPING = 0.8;
private static final double FRICTION = 0.98;

// Face properties
private int faceX = INITIAL_X;
private int faceY = INITIAL_Y;
private int faceDiameter = INITIAL_DIAMETER;
private Color faceColor = Color.YELLOW;
private double blinkProgress = 0;
private boolean isBlinking = false;
private double smileAngle = 0;

// Animation properties
private Timer pulseTimer;
private Timer blinkTimer;
private Timer particleTimer;
private Timer rainbowTimer;
private Timer physicsTimer;
private double pulseScale = 1.0;
private boolean pulseExpanding = true;
private float hue = 0.0f;
private boolean rainbowMode = false;

// Particle system
private ArrayList<Particle> particles = new ArrayList<>();
private Random random = new Random();

// Trail system
private LinkedList<TrailPoint> trailPoints = new LinkedList<>();
private Point lastPosition = new Point(INITIAL_X + INITIAL_DIAMETER/2, INITIAL_Y + INITIAL_DIAMETER/2);

// Mouse interaction
private boolean dragging = false;
private int dragOffsetX, dragOffsetY;
private boolean resizing = false;
private int lastMouseX, lastMouseY;

// Physics properties
private boolean gravityMode = false;
private double velocityX = 0;
private double velocityY = 0;
private long lastPhysicsUpdate = System.currentTimeMillis();

// Animation modes
private boolean starMode = false;
private double rotationAngle = 0;

public AnimatedSmileyFace() {
    setPreferredSize(new Dimension(800, 600));
    setBackground(new Color(30, 30, 50));
    addMouseListener(this);
    addMouseMotionListener(this);
    
    // Initialize timers
    initializeTimers();
}

private void initializeTimers() {
    // Pulse animation timer
    pulseTimer = new Timer(50, e -> {
        if (pulseExpanding) {
            pulseScale += 0.01;
            if (pulseScale >= 1.05) {
                pulseExpanding = false;
            }
        } else {
            pulseScale -= 0.01;
            if (pulseScale <= 0.95) {
                pulseExpanding = true;
            }
        }
        
        // Animate smile
        smileAngle += 0.05;
        
        repaint();
    });
    pulseTimer.start();
    
    // Blinking animation timer
    blinkTimer = new Timer(3000, e -> {
        if (!isBlinking) {
            isBlinking = true;
            
            // Create a one-time timer for the blink animation
            Timer singleBlinkTimer = new Timer(50, event -> {
                blinkProgress += 0.1;
                if (blinkProgress >= 1.0) {
                    blinkProgress = 0;
                    isBlinking = false;
                    ((Timer)event.getSource()).stop();
                }
                repaint();
            });
            singleBlinkTimer.start();
        }
    });
    blinkTimer.start();
    
    // Particle system timer
    particleTimer = new Timer(40, e -> {
        // Update existing particles
        for (int i = particles.size() - 1; i >= 0; i--) {
            Particle p = particles.get(i);
            p.update();
            if (p.isDead()) {
                particles.remove(i);
            }
        }
        
        // Add new particles occasionally
        if (random.nextInt(10) == 0) {
            addParticle();
        }
        
        repaint();
    });
    particleTimer.start();
    
    // Rainbow color timer
    rainbowTimer = new Timer(50, e -> {
        if (rainbowMode) {
            hue += 0.01f;
            if (hue > 1.0f) {
                hue = 0.0f;
            }
            faceColor = Color.getHSBColor(hue, 0.8f, 1.0f);
        }
        
        // Star mode rotation
        if (starMode) {
            rotationAngle += 0.02;
        }
        
        repaint();
    });
    rainbowTimer.start();
    
    // Physics timer
    physicsTimer = new Timer(16, e -> {
        if (gravityMode && !dragging) {
            updatePhysics();
        }
    });
    physicsTimer.start();
}

private void updatePhysics() {
    long currentTime = System.currentTimeMillis();
    double deltaTime = (currentTime - lastPhysicsUpdate) / 1000.0;
    lastPhysicsUpdate = currentTime;
    
    // Apply gravity
    velocityY += GRAVITY;
    
    // Apply velocity
    faceX += velocityX * deltaTime * 60;
    faceY += velocityY * deltaTime * 60;
    
    // Check boundaries
    int centerX = faceX + faceDiameter / 2;
    int centerY = faceY + faceDiameter / 2;
    int radius = faceDiameter / 2;
    
    // Bounce off walls
    if (centerX - radius < 0) {
        faceX = 0;
        velocityX = Math.abs(velocityX) * BOUNCE_DAMPING;
        // Add bounce particles
        addBounceParticles(centerX - radius, centerY, 10, -1, 0);
    } else if (centerX + radius > getWidth()) {
        faceX = getWidth() - faceDiameter;
        velocityX = -Math.abs(velocityX) * BOUNCE_DAMPING;
        // Add bounce particles
        addBounceParticles(centerX + radius, centerY, 10, 1, 0);
    }
    
    // Bounce off floor and ceiling
    if (centerY - radius < 0) {
        faceY = 0;
        velocityY = Math.abs(velocityY) * BOUNCE_DAMPING;
        // Add bounce particles
        addBounceParticles(centerX, centerY - radius, 10, 0, -1);
    } else if (centerY + radius > getHeight()) {
        faceY = getHeight() - faceDiameter;
        velocityY = -Math.abs(velocityY) * BOUNCE_DAMPING;
        // Add bounce particles
        addBounceParticles(centerX, centerY + radius, 10, 0, 1);
    }
    
    // Apply friction
    velocityX *= FRICTION;
    velocityY *= FRICTION;
    
    // Add trail points when moving
    if (Math.abs(velocityX) > 0.5 || Math.abs(velocityY) > 0.5) {
        addTrailPoint(centerX, centerY);
    }
    
    repaint();
}

private void addParticle() {
    int centerX = faceX + faceDiameter / 2;
    int centerY = faceY + faceDiameter / 2;
    double angle = random.nextDouble() * Math.PI * 2;
    double distance = (faceDiameter / 2) * 0.9;
    int x = (int)(centerX + Math.cos(angle) * distance);
    int y = (int)(centerY + Math.sin(angle) * distance);
    
    particles.add(new Particle(x, y));
}

private void addBounceParticles(int x, int y, int count, int dirX, int dirY) {
    for (int i = 0; i < count; i++) {
        double angle;
        if (dirX != 0) {
            angle = dirX > 0 ? Math.PI : 0;
            angle += (random.nextDouble() - 0.5) * Math.PI;
        } else {
            angle = dirY > 0 ? Math.PI * 1.5 : Math.PI * 0.5;
            angle += (random.nextDouble() - 0.5) * Math.PI;
        }
        
        double speed = 2 + random.nextDouble() * 3;
        double vx = Math.cos(angle) * speed;
        double vy = Math.sin(angle) * speed;
        
        particles.add(new BounceParticle(x, y, vx, vy));
    }
}

private void addTrailPoint(int x, int y) {
    // Only add trail point if we've moved enough
    double distance = Point.distance(lastPosition.x, lastPosition.y, x, y);
    if (distance > 5) {
        trailPoints.addLast(new TrailPoint(x, y));
        lastPosition.setLocation(x, y);
        
        // Limit the number of trail points
        while (trailPoints.size() > MAX_TRAIL_POINTS) {
            trailPoints.removeFirst();
        }
    }
}

public void toggleRainbowMode() {
    rainbowMode = !rainbowMode;
    if (!rainbowMode) {
        faceColor = Color.YELLOW;
    }
}

public void toggleGravityMode() {
    gravityMode = !gravityMode;
    if (gravityMode) {
        // Initialize with a small upward velocity for fun
        velocityY = -5;
    } else {
        // Reset velocity when turning off gravity
        velocityX = 0;
        velocityY = 0;
    }
}

public void toggleStarMode() {
    starMode = !starMode;
}

@Override
protected void paintComponent(Graphics g) {
    super.paintComponent(g);
    Graphics2D g2d = (Graphics2D) g;
    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    
    // Draw background with gradient
    GradientPaint bgGradient = new GradientPaint(
        0, 0, new Color(20, 20, 40),
        getWidth(), getHeight(), new Color(60, 60, 100)
    );
    g2d.setPaint(bgGradient);
    g2d.fillRect(0, 0, getWidth(), getHeight());
    
    // Draw trails
    drawTrails(g2d);
    
    // Calculate center of face
    int centerX = faceX + faceDiameter / 2;
    int centerY = faceY + faceDiameter / 2;
    
    // Apply pulse scaling
    int scaledDiameter = (int)(faceDiameter * pulseScale);
    int scaledX = centerX - scaledDiameter / 2;
    int scaledY = centerY - scaledDiameter / 2;
    
    // Draw face glow
    drawGlow(g2d, scaledX, scaledY, scaledDiameter);
    
    // Draw face
    if (starMode) {
        drawStar(g2d, centerX, centerY, scaledDiameter);
    } else {
        drawFace(g2d, scaledX, scaledY, scaledDiameter);
    }
    
    // Draw eyes
    drawEyes(g2d, centerX, centerY, scaledDiameter);
    
    // Draw smile
    drawSmile(g2d, centerX, centerY, scaledDiameter);
    
    // Draw particles
    for (Particle p : particles) {
        p.draw(g2d);
    }
}

private void drawTrails(Graphics2D g2d) {
    if (trailPoints.size() < 2) return;
    
    // Create trail path
    Path2D.Double trailPath = new Path2D.Double();
    TrailPoint first = trailPoints.getFirst();
    trailPath.moveTo(first.x, first.y);
    
    for (TrailPoint point : trailPoints) {
        trailPath.lineTo(point.x, point.y);
    }
    
    // Draw trail with gradient and varying thickness
    g2d.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    
    // Draw multiple trails with decreasing opacity
    Composite originalComposite = g2d.getComposite();
    
    for (int i = 0; i < trailPoints.size() - 1; i++) {
        TrailPoint p1 = trailPoints.get(i);
        TrailPoint p2 = trailPoints.get(i + 1);
        
        float alpha = (float)(i + 1) / trailPoints.size();
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha * 0.3f));
        
        Color trailColor = rainbowMode ? 
            Color.getHSBColor((hue + alpha * 0.5f) % 1.0f, 0.8f, 1.0f) : 
            new Color(255, 255, 150);
            
        g2d.setColor(trailColor);
        g2d.setStroke(new BasicStroke(10 * alpha, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2d.drawLine(p1.x, p1.y, p2.x, p2.y);
    }
    
    g2d.setComposite(originalComposite);
}

private void drawGlow(Graphics2D g2d, int x, int y, int diameter) {
    // Create a soft glow around the face
    Color glowColor = rainbowMode ? 
        new Color(Color.HSBtoRGB(hue, 0.7f, 0.7f)) : 
        new Color(255, 255, 200);
        
    for (int i = 3; i >= 0; i--) {
        float alpha = 0.1f - (i * 0.02f);
        g2d.setColor(new Color(
            glowColor.getRed()/255f, 
            glowColor.getGreen()/255f, 
            glowColor.getBlue()/255f, 
            alpha
        ));
        int glowSize = diameter + (i * 20);
        int glowX = x - (i * 10);
        int glowY = y - (i * 10);
        g2d.fillOval(glowX, glowY, glowSize, glowSize);
    }
}

private void drawFace(Graphics2D g2d, int x, int y, int diameter) {
    // Create gradient for face
    Color centerColor = faceColor;
    Color edgeColor = new Color(
        Math.max(0, centerColor.getRed() - 40),
        Math.max(0, centerColor.getGreen() - 40),
        Math.max(0, centerColor.getBlue() - 40)
    );
    
    RadialGradientPaint faceGradient = new RadialGradientPaint(
        new Point(x + diameter/2, y + diameter/2),
        diameter/2,
        new float[] {0.0f, 1.0f},
        new Color[] {centerColor, edgeColor}
    );
    
    g2d.setPaint(faceGradient);
    g2d.fillOval(x, y, diameter, diameter);
    
    // Draw face outline
    g2d.setColor(new Color(100, 100, 100, 100));
    g2d.setStroke(new BasicStroke(2));
    g2d.drawOval(x, y, diameter, diameter);
}

private void drawStar(Graphics2D g2d, int centerX, int centerY, int diameter) {
    int radius = diameter / 2;
    int innerRadius = radius * 2/5;
    int numPoints = 8;
    
    // Create star path
    Path2D.Double starPath = new Path2D.Double();
    
    for (int i = 0; i < numPoints * 2; i++) {
        double angle = rotationAngle + (Math.PI * i / numPoints);
        double r = (i % 2 == 0) ? radius : innerRadius;
        double x = centerX + r * Math.cos(angle);
        double y = centerY + r * Math.sin(angle);
        
        if (i == 0) {
            starPath.moveTo(x, y);
        } else {
            starPath.lineTo(x, y);
        }
    }
    starPath.closePath();
    
    // Fill star with gradient
    Color centerColor = faceColor;
    Color edgeColor = new Color(
        Math.max(0, centerColor.getRed() - 40),
        Math.max(0, centerColor.getGreen() - 40),
        Math.max(0, centerColor.getBlue() - 40)
    );
    
    RadialGradientPaint starGradient = new RadialGradientPaint(
        new Point(centerX, centerY),
        radius,
        new float[] {0.0f, 1.0f},
        new Color[] {centerColor, edgeColor}
    );
    
    g2d.setPaint(starGradient);
    g2d.fill(starPath);
    
    // Draw star outline
    g2d.setColor(new Color(100, 100, 100, 100));
    g2d.setStroke(new BasicStroke(2));
    g2d.draw(starPath);
}

private void drawEyes(Graphics2D g2d, int centerX, int centerY, int diameter) {
    int eyeSize = diameter / 10;
    int eyeOffsetX = diameter / 6;
    int eyeOffsetY = diameter / 8;
    
    // Calculate eye positions
    int leftEyeX = centerX - eyeOffsetX - eyeSize/2;
    int rightEyeX = centerX + eyeOffsetX - eyeSize/2;
    int eyeY = centerY - eyeOffsetY - eyeSize/2;
    
    // Calculate blink factor (0 to 1)
    double blinkFactor = 0;
    if (isBlinking) {
        // Create a sine curve for the blink animation (up then down)
        blinkFactor = Math.sin(blinkProgress * Math.PI);
    }
    
    // Draw eye whites with adjusted height for blinking
    int eyeHeight = (int)(eyeSize * (1.0 - blinkFactor * 0.9));
    int eyeYOffset = (eyeSize - eyeHeight) / 2;
    
    g2d.setColor(Color.WHITE);
    g2d.fillOval(leftEyeX, eyeY + eyeYOffset, eyeSize, eyeHeight);
    g2d.fillOval(rightEyeX, eyeY + eyeYOffset, eyeSize, eyeHeight);
    
    // Calculate pupil size and position
    int pupilSize = eyeSize / 2;
    int pupilHeight = (int)(pupilSize * (1.0 - blinkFactor * 0.9));
    int pupilXOffset = (eyeSize - pupilSize) / 2;
    int pupilYOffset = (eyeHeight - pupilHeight) / 2 + eyeYOffset;
    
    // Draw pupils
    g2d.setColor(Color.BLACK);
    g2d.fillOval(
        leftEyeX + pupilXOffset, 
        eyeY + pupilYOffset, 
        pupilSize, 
        pupilHeight
    );
    g2d.fillOval(
        rightEyeX + pupilXOffset, 
        eyeY + pupilYOffset, 
        pupilSize, 
        pupilHeight
    );
}

private void drawSmile(Graphics2D g2d, int centerX, int centerY, int diameter) {
    int smileWidth = diameter / 2;
    int smileHeight = diameter / 5;
    
    // Adjust smile height based on sine wave for animation
    smileHeight += (int)(smileHeight * 0.2 * Math.sin(smileAngle));
    
    int smileX = centerX - smileWidth / 2;
    int smileY = centerY + diameter / 8;
    
    // Draw smile
    g2d.setColor(Color.BLACK);
    g2d.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    
    Arc2D.Double smile = new Arc2D.Double(
        smileX, smileY, smileWidth, smileHeight, 180, 180, Arc2D.OPEN
    );
    g2d.draw(smile);
}

// Trail point class
private static class TrailPoint {
    int x, y;
    
    public TrailPoint(int x, int y) {
        this.x = x;
        this.y = y;
    }
}

// Particle class for special effects
private class Particle {
    protected double x, y;
    protected double vx, vy;
    protected int size;
    protected int life;
    protected int maxLife;
    protected Color color;
    
    public Particle(int x, int y) {
        this.x = x;
        this.y = y;
        this.vx = (random.nextDouble() - 0.5) * 2;
        this.vy = (random.nextDouble() - 0.5) * 2;
        this.size = random.nextInt(5) + 2;
        this.maxLife = random.nextInt(30) + 20;
        this.life = maxLife;
        
        if (rainbowMode) {
            this.color = Color.getHSBColor(random.nextFloat(), 0.8f, 1.0f);
        } else {
            this.color = new Color(255, 255, 150);
        }
    }
    
    public void update() {
        x += vx;
        y += vy;
        life--;
    }
    
    public boolean isDead() {
        return life <= 0;
    }
    
    public void draw(Graphics2D g2d) {
        float alpha = (float)life / maxLife;
        g2d.setColor(new Color(
            color.getRed()/255f, 
            color.getGreen()/255f, 
            color.getBlue()/255f, 
            alpha
        ));
        
        g2d.fillOval((int)x - size/2, (int)y - size/2, size, size);
    }
}

// Special particle for bounce effects
private class BounceParticle extends Particle {
    public BounceParticle(int x, int y, double vx, double vy) {
        super(x, y);
        this.vx = vx;
        this.vy = vy;
        this.size = random.nextInt(4) + 2;
        this.maxLife = random.nextInt(20) + 10;
        this.life = maxLife;
        
        // Brighter colors for bounce particles
        if (rainbowMode) {
            this.color = Color.getHSBColor(random.nextFloat(), 0.9f, 1.0f);
        } else {
            this.color = new Color(255, 255, 200);
        }
    }
    
    @Override
    public void update() {
        x += vx;
        y += vy;
        vy += 0.1; // Small gravity effect
        life--;
    }
}

// Mouse event handling for dragging and resizing
@Override
public void mousePressed(MouseEvent e) {
    int mouseX = e.getX();
    int mouseY = e.getY();
    lastMouseX = mouseX;
    lastMouseY = mouseY;
    
    // Check if mouse is near the edge for resizing
    int centerX = faceX + faceDiameter / 2;
    int centerY = faceY + faceDiameter / 2;
    double distance = Math.sqrt(Math.pow(mouseX - centerX, 2) + Math.pow(mouseY - centerY, 2));
    
    if (Math.abs(distance - faceDiameter/2) < RESIZE_TOLERANCE) {
        resizing = true;
    } else if (isInsideFace(mouseX, mouseY)) {
        dragging = true;
        dragOffsetX = mouseX - faceX;
        dragOffsetY = mouseY - faceY;
        
        // Reset velocity when starting to drag
        velocityX = 0;
        velocityY = 0;
    }
}

@Override
public void mouseReleased(MouseEvent e) {
    if (dragging && gravityMode) {
        // Calculate velocity based on mouse movement
        int mouseX = e.getX();
        int mouseY = e.getY();
        
        // Calculate velocity based on the movement during drag
        velocityX = (mouseX - lastMouseX) * 0.2;
        velocityY = (mouseY - lastMouseY) * 0.2;
    }
    
    dragging = false;
    resizing = false;
    setCursor(Cursor.getDefaultCursor());
}

@Override
public void mouseDragged(MouseEvent e) {
    int mouseX = e.getX();
    int mouseY = e.getY();
    
    if (resizing) {
        // Calculate new diameter based on distance from center
        int centerX = faceX + faceDiameter / 2;
        int centerY = faceY + faceDiameter / 2;
        int deltaX = mouseX - centerX;
        int deltaY = mouseY - centerY;
        int newDiameter = (int)(2 * Math.sqrt(deltaX * deltaX + deltaY * deltaY));
        
        // Enforce minimum size
        if (newDiameter >= MIN_DIAMETER) {
            // Adjust position to keep the face centered
            faceX = centerX - newDiameter / 2;
            faceY = centerY - newDiameter / 2;
            faceDiameter = newDiameter;
        }
    } else if (dragging) {
        int oldX = faceX;
        int oldY = faceY;
        
        faceX = mouseX - dragOffsetX;
        faceY = mouseY - dragOffsetY;
        
        // Add trail points when dragging
        int centerX = faceX + faceDiameter / 2;
        int centerY = faceY + faceDiameter / 2;
        addTrailPoint(centerX, centerY);
    }
    
    lastMouseX = mouseX;
    lastMouseY = mouseY;
    
    repaint();
}

@Override
public void mouseMoved(MouseEvent e) {
    int mouseX = e.getX();
    int mouseY = e.getY();
    
    // Change cursor when hovering over edge for resize
    int centerX = faceX + faceDiameter / 2;
    int centerY = faceY + faceDiameter / 2;
    double distance = Math.sqrt(Math.pow(mouseX - centerX, 2) + Math.pow(mouseY - centerY, 2));
    
    if (Math.abs(distance - faceDiameter/2) < RESIZE_TOLERANCE) {
        setCursor(Cursor.getPredefinedCursor(Cursor.SE_RESIZE_CURSOR));
    } else if (isInsideFace(mouseX, mouseY)) {
        setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
    } else {
        setCursor(Cursor.getDefaultCursor());
    }
}

private boolean isInsideFace(int x, int y) {
    int centerX = faceX + faceDiameter / 2;
    int centerY = faceY + faceDiameter / 2;
    double distance = Math.sqrt(Math.pow(x - centerX, 2) + Math.pow(y - centerY, 2));
    return distance <= faceDiameter / 2;
}

// Unused mouse methods
@Override public void mouseClicked(MouseEvent e) {}
@Override public void mouseEntered(MouseEvent e) {}
@Override public void mouseExited(MouseEvent e) {}

// Main method to create and show GUI
public static void main(String[] args) {
    SwingUtilities.invokeLater(() -> {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        JFrame frame = new JFrame("Animated Smiley Face");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        
        // Create main panel
        JPanel mainPanel = new JPanel(new BorderLayout());
        
        // Create smiley panel
        AnimatedSmileyFace smileyPanel = new AnimatedSmileyFace();
        mainPanel.add(smileyPanel, BorderLayout.CENTER);
        
        // Create control panel
        JPanel controlPanel = new JPanel();
        controlPanel.setBackground(new Color(40, 40, 60));
        
        JButton rainbowButton = new JButton("Toggle Rainbow");
        rainbowButton.addActionListener(e -> smileyPanel.toggleRainbowMode());
        controlPanel.add(rainbowButton);
        
        JButton gravityButton = new JButton("Toggle Gravity");
        gravityButton.addActionListener(e -> smileyPanel.toggleGravityMode());
        controlPanel.add(gravityButton);
        
        mainPanel.add(controlPanel, BorderLayout.SOUTH);
        
        frame.add(mainPanel);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    });
}
}