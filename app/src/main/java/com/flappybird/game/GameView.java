package com.flappybird.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    public static final int STATE_READY = 0;
    public static final int STATE_PLAYING = 1;
    public static final int STATE_GAME_OVER = 2;

    private int gameState = STATE_READY;

    private Thread gameThread;
    private boolean isRunning;
    private static final int TARGET_FPS = 60;
    private static final long FRAME_PERIOD = 1000 / TARGET_FPS;

    private int screenWidth, screenHeight;

    // Bird - easy physics
    private float birdX, birdY;
    private float birdVelocity;
    private float birdRotation;
    private int birdFrame;
    private long lastFrameTime;
    private static final float GRAVITY = 0.35f;
    private static final float FLAP_VELOCITY = -7.5f;
    private static final float MAX_VELOCITY = 8f;
    private static final float BIRD_WIDTH = 51f;
    private static final float BIRD_HEIGHT = 36f;
    private float birdScale = 1.5f;

    // Hitbox is much smaller than visual bird for forgiving gameplay
    private static final float HITBOX_SHRINK_X = 16f;
    private static final float HITBOX_SHRINK_Y = 12f;

    // Pipes
    private List<Pipe> pipes;
    private static final float PIPE_WIDTH = 78f;
    private static final float PIPE_GAP = 220f;
    private static final float PIPE_SPEED = 2.8f;
    private static final float PIPE_SPAWN_DISTANCE = 280f;
    private float pipeScale = 1.0f;
    private Random random;

    // Ground
    private float groundY;
    private float groundScrollX;
    private static final float GROUND_HEIGHT = 150f;
    private static final float GROUND_SPEED = 2.8f;

    // Score
    private int score;
    private int bestScore;
    private SharedPreferences prefs;

    // Pixel bird bitmaps (3 frames)
    private Bitmap[] birdBitmaps;
    private static final int PX = 4;

    // 0=transparent,1=black,2=yellow,3=dark yellow,4=white,5=orange,6=dark orange
    private static final int[][][] BIRD_PIXELS = {
        // Frame 0 - wing up
        {
            {0,0,0,0,0,1,1,1,1,1,0,0,0,0,0,0,0},
            {0,0,0,0,1,2,2,2,2,2,1,1,1,0,0,0,0},
            {0,0,0,1,2,2,2,2,2,2,1,4,4,1,0,0,0},
            {0,0,1,1,1,2,2,2,2,2,1,4,1,4,1,0,0},
            {0,1,4,4,4,1,2,2,2,2,2,1,1,4,1,0,0},
            {0,1,4,4,4,1,2,2,2,2,2,2,1,1,1,1,0},
            {1,4,4,4,4,4,1,2,2,2,2,2,1,5,5,5,1},
            {1,1,1,1,1,1,1,2,2,3,3,1,1,5,5,5,1},
            {0,0,0,1,2,2,2,3,3,3,3,1,5,5,5,5,1},
            {0,0,0,0,1,2,3,3,3,3,1,1,5,5,5,1,0},
            {0,0,0,0,0,1,1,3,3,1,1,6,1,1,1,0,0},
            {0,0,0,0,0,0,0,1,1,1,0,0,0,0,0,0,0},
        },
        // Frame 1 - wing mid
        {
            {0,0,0,0,0,1,1,1,1,1,0,0,0,0,0,0,0},
            {0,0,0,0,1,2,2,2,2,2,1,1,1,0,0,0,0},
            {0,0,0,1,2,2,2,2,2,2,1,4,4,1,0,0,0},
            {0,0,0,1,2,2,2,2,2,2,1,4,1,4,1,0,0},
            {0,1,1,1,1,1,2,2,2,2,2,1,1,4,1,0,0},
            {1,4,4,4,1,1,2,2,2,2,2,2,1,1,1,1,0},
            {1,4,4,4,4,1,1,2,2,2,2,2,1,5,5,5,1},
            {0,1,1,1,1,1,1,2,2,3,3,1,1,5,5,5,1},
            {0,0,0,1,2,2,2,3,3,3,3,1,5,5,5,5,1},
            {0,0,0,0,1,2,3,3,3,3,1,1,5,5,5,1,0},
            {0,0,0,0,0,1,1,3,3,1,1,6,1,1,1,0,0},
            {0,0,0,0,0,0,0,1,1,1,0,0,0,0,0,0,0},
        },
        // Frame 2 - wing down
        {
            {0,0,0,0,0,1,1,1,1,1,0,0,0,0,0,0,0},
            {0,0,0,0,1,2,2,2,2,2,1,1,1,0,0,0,0},
            {0,0,0,1,2,2,2,2,2,2,1,4,4,1,0,0,0},
            {0,0,0,1,2,2,2,2,2,2,1,4,1,4,1,0,0},
            {0,0,0,1,2,2,2,2,2,2,2,1,1,4,1,0,0},
            {0,0,0,1,2,2,2,2,2,2,2,2,1,1,1,1,0},
            {0,0,0,1,1,2,2,2,2,2,2,2,1,5,5,5,1},
            {0,1,1,4,4,1,1,2,2,3,3,1,1,5,5,5,1},
            {1,4,4,4,4,1,2,3,3,3,3,1,5,5,5,5,1},
            {0,1,1,1,1,1,2,3,3,3,1,1,5,5,5,1,0},
            {0,0,0,0,0,1,1,3,3,1,1,6,1,1,1,0,0},
            {0,0,0,0,0,0,0,1,1,1,0,0,0,0,0,0,0},
        },
    };

    private static final int[] PALETTE = {
        0x00000000, 0xFF000000, 0xFFFFE400, 0xFFC8A000,
        0xFFFFFFFF, 0xFFFF6400, 0xFFE84800,
    };

    // Colors
    private static final int SKY_COLOR_TOP = Color.rgb(78, 192, 202);
    private static final int SKY_COLOR_BOTTOM = Color.rgb(184, 236, 196);
    private static final int GROUND_COLOR = Color.rgb(222, 216, 149);
    private static final int GROUND_DARK = Color.rgb(192, 178, 108);
    private static final int GROUND_STRIPE = Color.rgb(100, 224, 117);
    private static final int PIPE_GREEN = Color.rgb(84, 174, 58);
    private static final int PIPE_GREEN_LIGHT = Color.rgb(116, 210, 76);
    private static final int PIPE_GREEN_DARK = Color.rgb(60, 130, 40);
    private static final int PIPE_LIP_DARK = Color.rgb(40, 100, 28);

    // Paints
    private Paint skyPaint, pipePaint, pipeLightPaint, pipeDarkPaint;
    private Paint groundPaint, groundStripePaint;
    private Paint scorePaint, scoreOutlinePaint;
    private Paint overlayPaint, buttonTextPaint;

    private int flashAlpha = 0;
    private boolean flashing = false;
    private float floatOffset = 0;
    private float floatDirection = 1;
    private RectF playButton;
    private boolean scoreboardVisible = false;
    private long gameOverTime = 0;

    public GameView(Context context) { super(context); init(); }
    public GameView(Context context, AttributeSet attrs) { super(context, attrs); init(); }

    private void init() {
        getHolder().addCallback(this);
        setFocusable(true);
        random = new Random();
        pipes = new ArrayList<>();
        prefs = getContext().getSharedPreferences("flappy_prefs", Context.MODE_PRIVATE);
        bestScore = prefs.getInt("best_score", 0);

        buildBirdBitmaps();

        skyPaint = new Paint();
        pipePaint = new Paint(Paint.ANTI_ALIAS_FLAG); pipePaint.setColor(PIPE_GREEN);
        pipeLightPaint = new Paint(Paint.ANTI_ALIAS_FLAG); pipeLightPaint.setColor(PIPE_GREEN_LIGHT);
        pipeDarkPaint = new Paint(Paint.ANTI_ALIAS_FLAG); pipeDarkPaint.setColor(PIPE_GREEN_DARK);
        groundPaint = new Paint(Paint.ANTI_ALIAS_FLAG); groundPaint.setColor(GROUND_COLOR);
        groundStripePaint = new Paint(Paint.ANTI_ALIAS_FLAG); groundStripePaint.setColor(GROUND_STRIPE);

        scorePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        scorePaint.setColor(Color.WHITE); scorePaint.setTextSize(80);
        scorePaint.setTextAlign(Paint.Align.CENTER); scorePaint.setTypeface(Typeface.DEFAULT_BOLD);
        scorePaint.setShadowLayer(4, 2, 2, Color.argb(128, 0, 0, 0));

        scoreOutlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        scoreOutlinePaint.setColor(Color.BLACK); scoreOutlinePaint.setTextSize(80);
        scoreOutlinePaint.setTextAlign(Paint.Align.CENTER); scoreOutlinePaint.setTypeface(Typeface.DEFAULT_BOLD);
        scoreOutlinePaint.setStyle(Paint.Style.STROKE); scoreOutlinePaint.setStrokeWidth(5);

        overlayPaint = new Paint();
        buttonTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        buttonTextPaint.setColor(Color.WHITE); buttonTextPaint.setTextSize(36);
        buttonTextPaint.setTextAlign(Paint.Align.CENTER); buttonTextPaint.setTypeface(Typeface.DEFAULT_BOLD);
    }

    private void buildBirdBitmaps() {
        birdBitmaps = new Bitmap[3];
        for (int f = 0; f < 3; f++) {
            int rows = BIRD_PIXELS[f].length;
            int cols = BIRD_PIXELS[f][0].length;
            Bitmap bmp = Bitmap.createBitmap(cols * PX, rows * PX, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            Paint p = new Paint();
            for (int r = 0; r < rows; r++) {
                for (int col = 0; col < cols; col++) {
                    int idx = BIRD_PIXELS[f][r][col];
                    if (idx != 0) {
                        p.setColor(PALETTE[idx]);
                        c.drawRect(col * PX, r * PX, (col + 1) * PX, (r + 1) * PX, p);
                    }
                }
            }
            birdBitmaps[f] = bmp;
        }
    }

    private void resetGame() {
        birdX = screenWidth * 0.3f;
        birdY = screenHeight * 0.4f;
        birdVelocity = 0; birdRotation = 0; birdFrame = 0;
        lastFrameTime = System.currentTimeMillis();
        pipes.clear(); score = 0; groundScrollX = 0;
        flashAlpha = 0; flashing = false; scoreboardVisible = false;
        floatOffset = 0; floatDirection = 1;
    }

    private void spawnPipe() {
        float minY = PIPE_GAP + 80;
        float maxY = groundY - PIPE_GAP - 80;
        float gapCenter = minY + random.nextFloat() * (maxY - minY);
        Pipe pipe = new Pipe();
        pipe.x = screenWidth + PIPE_WIDTH;
        pipe.gapTop = gapCenter - PIPE_GAP / 2;
        pipe.gapBottom = gapCenter + PIPE_GAP / 2;
        pipe.scored = false;
        pipes.add(pipe);
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        screenWidth = getWidth(); screenHeight = getHeight();
        groundY = screenHeight - GROUND_HEIGHT;
        pipeScale = screenWidth / 400f;
        resetGame();
        isRunning = true;
        gameThread = new Thread(this);
        gameThread.start();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int w, int h) {
        screenWidth = w; screenHeight = h; groundY = screenHeight - GROUND_HEIGHT;
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        isRunning = false;
        try { if (gameThread != null) gameThread.join(); } catch (InterruptedException e) {}
    }

    @Override
    public void run() {
        while (isRunning) {
            long startTime = System.currentTimeMillis();
            update();
            Canvas canvas = null;
            try {
                canvas = getHolder().lockCanvas();
                if (canvas != null) { synchronized (getHolder()) { draw(canvas); } }
            } finally {
                if (canvas != null) getHolder().unlockCanvasAndPost(canvas);
            }
            long sleepTime = FRAME_PERIOD - (System.currentTimeMillis() - startTime);
            if (sleepTime > 0) try { Thread.sleep(sleepTime); } catch (InterruptedException e) {}
        }
    }

    private void update() {
        if (gameState == STATE_READY) {
            floatOffset += floatDirection * 0.4f;
            if (floatOffset > 10 || floatOffset < -10) floatDirection *= -1;
            groundScrollX -= GROUND_SPEED;
            if (groundScrollX <= -48) groundScrollX += 48;
            long now = System.currentTimeMillis();
            if (now - lastFrameTime > 150) { birdFrame = (birdFrame + 1) % 3; lastFrameTime = now; }
            return;
        }

        if (gameState == STATE_GAME_OVER) {
            if (birdY < groundY - BIRD_HEIGHT * birdScale) {
                birdVelocity += GRAVITY * 1.5f;
                if (birdVelocity > MAX_VELOCITY) birdVelocity = MAX_VELOCITY;
                birdY += birdVelocity;
                birdRotation = Math.min(birdRotation + 5, 90);
            }
            if (flashing && flashAlpha > 0) { flashAlpha -= 15; if (flashAlpha < 0) flashAlpha = 0; }
            if (!scoreboardVisible && System.currentTimeMillis() - gameOverTime > 500) scoreboardVisible = true;
            return;
        }

        // Playing
        birdVelocity += GRAVITY;
        if (birdVelocity > MAX_VELOCITY) birdVelocity = MAX_VELOCITY;
        birdY += birdVelocity;

        if (birdVelocity < 0) birdRotation = Math.max(birdRotation - 5, -25);
        else birdRotation = Math.min(birdRotation + 1.5f, 90);

        long now = System.currentTimeMillis();
        if (now - lastFrameTime > 120) { birdFrame = (birdFrame + 1) % 3; lastFrameTime = now; }

        groundScrollX -= GROUND_SPEED;
        if (groundScrollX <= -48) groundScrollX += 48;

        if (pipes.isEmpty() || pipes.get(pipes.size() - 1).x < screenWidth - PIPE_SPAWN_DISTANCE) spawnPipe();

        Iterator<Pipe> iter = pipes.iterator();
        while (iter.hasNext()) {
            Pipe pipe = iter.next();
            pipe.x -= PIPE_SPEED;
            if (!pipe.scored && pipe.x + PIPE_WIDTH * pipeScale < birdX) { score++; pipe.scored = true; }
            if (pipe.x + PIPE_WIDTH * pipeScale < -20) iter.remove();
        }

        // Collision with SMALL hitbox
        float bw = BIRD_WIDTH * birdScale;
        float bh = BIRD_HEIGHT * birdScale;
        RectF birdRect = new RectF(
            birdX - bw / 2 + HITBOX_SHRINK_X,
            birdY - bh / 2 + HITBOX_SHRINK_Y,
            birdX + bw / 2 - HITBOX_SHRINK_X,
            birdY + bh / 2 - HITBOX_SHRINK_Y
        );

        if (birdY + bh / 2 >= groundY) { gameOver(); return; }
        if (birdY - bh / 2 <= 0) { birdY = bh / 2; birdVelocity = 0; }

        for (Pipe pipe : pipes) {
            float pw = PIPE_WIDTH * pipeScale;
            RectF topPipe = new RectF(pipe.x, 0, pipe.x + pw, pipe.gapTop);
            RectF bottomPipe = new RectF(pipe.x, pipe.gapBottom, pipe.x + pw, groundY);
            if (RectF.intersects(birdRect, topPipe) || RectF.intersects(birdRect, bottomPipe)) {
                gameOver(); return;
            }
        }
    }

    private void gameOver() {
        gameState = STATE_GAME_OVER;
        gameOverTime = System.currentTimeMillis();
        flashing = true; flashAlpha = 200;
        if (score > bestScore) { bestScore = score; prefs.edit().putInt("best_score", bestScore).apply(); }
    }

    @Override
    public void draw(Canvas canvas) {
        super.draw(canvas);
        if (canvas == null) return;
        drawBackground(canvas);
        drawPipes(canvas);
        drawGround(canvas);
        drawBird(canvas);
        drawUI(canvas);
        if (flashAlpha > 0) {
            overlayPaint.setColor(Color.argb(flashAlpha, 255, 255, 255));
            canvas.drawRect(0, 0, screenWidth, screenHeight, overlayPaint);
        }
    }

    private void drawBackground(Canvas canvas) {
        LinearGradient skyGradient = new LinearGradient(0, 0, 0, groundY,
            SKY_COLOR_TOP, SKY_COLOR_BOTTOM, Shader.TileMode.CLAMP);
        skyPaint.setShader(skyGradient);
        canvas.drawRect(0, 0, screenWidth, groundY, skyPaint);

        Paint cloudPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        cloudPaint.setColor(Color.argb(100, 255, 255, 255));
        drawCloud(canvas, cloudPaint, screenWidth * 0.15f, screenHeight * 0.12f, 60);
        drawCloud(canvas, cloudPaint, screenWidth * 0.55f, screenHeight * 0.08f, 80);
        drawCloud(canvas, cloudPaint, screenWidth * 0.85f, screenHeight * 0.18f, 50);

        Paint cityPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        cityPaint.setColor(Color.rgb(138, 210, 132));
        float cityBase = groundY - 40;
        float[] bws = {40,30,50,25,45,35,55,30,40,50,35,45,30,55,40};
        float[] bhs = {60,40,80,35,55,70,45,90,50,65,75,40,85,55,60};
        float bx = -20;
        for (int i = 0; i < bws.length && bx < screenWidth + 50; i++) {
            canvas.drawRect(bx, cityBase - bhs[i], bx + bws[i], cityBase, cityPaint);
            bx += bws[i] + 5;
        }

        Paint treePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        treePaint.setColor(Color.rgb(110, 192, 108));
        for (float tx = 0; tx < screenWidth; tx += 25) canvas.drawCircle(tx, cityBase + 5, 18, treePaint);
    }

    private void drawCloud(Canvas canvas, Paint p, float x, float y, float s) {
        canvas.drawCircle(x, y, s * 0.5f, p);
        canvas.drawCircle(x - s * 0.35f, y + s * 0.1f, s * 0.35f, p);
        canvas.drawCircle(x + s * 0.35f, y + s * 0.1f, s * 0.35f, p);
        canvas.drawCircle(x, y + s * 0.2f, s * 0.4f, p);
    }

    private void drawPipes(Canvas canvas) { for (Pipe pipe : pipes) drawPipe(canvas, pipe); }

    private void drawPipe(Canvas canvas, Pipe pipe) {
        float pw = PIPE_WIDTH * pipeScale, lh = 36, lo = 8;
        Paint lipOutline = new Paint(Paint.ANTI_ALIAS_FLAG);
        lipOutline.setColor(PIPE_LIP_DARK); lipOutline.setStyle(Paint.Style.STROKE); lipOutline.setStrokeWidth(3);

        canvas.drawRect(pipe.x, 0, pipe.x + pw, pipe.gapTop - lh, pipePaint);
        canvas.drawRect(pipe.x + 4, 0, pipe.x + pw * 0.3f, pipe.gapTop - lh, pipeLightPaint);
        canvas.drawRect(pipe.x + pw * 0.7f, 0, pipe.x + pw - 4, pipe.gapTop - lh, pipeDarkPaint);
        RectF topLip = new RectF(pipe.x - lo, pipe.gapTop - lh, pipe.x + pw + lo, pipe.gapTop);
        canvas.drawRoundRect(topLip, 4, 4, pipePaint);
        canvas.drawRect(pipe.x - lo + 4, pipe.gapTop - lh, pipe.x + pw * 0.3f, pipe.gapTop, pipeLightPaint);
        canvas.drawRoundRect(topLip, 4, 4, lipOutline);

        canvas.drawRect(pipe.x, pipe.gapBottom + lh, pipe.x + pw, groundY, pipePaint);
        canvas.drawRect(pipe.x + 4, pipe.gapBottom + lh, pipe.x + pw * 0.3f, groundY, pipeLightPaint);
        canvas.drawRect(pipe.x + pw * 0.7f, pipe.gapBottom + lh, pipe.x + pw - 4, groundY, pipeDarkPaint);
        RectF bottomLip = new RectF(pipe.x - lo, pipe.gapBottom, pipe.x + pw + lo, pipe.gapBottom + lh);
        canvas.drawRoundRect(bottomLip, 4, 4, pipePaint);
        canvas.drawRect(pipe.x - lo + 4, pipe.gapBottom, pipe.x + pw * 0.3f, pipe.gapBottom + lh, pipeLightPaint);
        canvas.drawRoundRect(bottomLip, 4, 4, lipOutline);
    }

    private void drawGround(Canvas canvas) {
        canvas.drawRect(0, groundY, screenWidth, groundY + 6, groundStripePaint);
        canvas.drawRect(0, groundY + 6, screenWidth, screenHeight, groundPaint);
        Paint pp = new Paint(Paint.ANTI_ALIAS_FLAG);
        pp.setColor(GROUND_DARK); pp.setStrokeWidth(3);
        for (float x = groundScrollX; x < screenWidth + 48; x += 48)
            for (float y = groundY + 20; y < screenHeight - 10; y += 30) {
                canvas.drawLine(x, y, x + 15, y, pp);
                canvas.drawLine(x + 24, y + 15, x + 39, y + 15, pp);
            }
    }

    private void drawBird(Canvas canvas) {
        canvas.save();
        float by = birdY + (gameState == STATE_READY ? floatOffset : 0);
        canvas.translate(birdX, by);
        canvas.rotate(birdRotation);
        Bitmap bmp = birdBitmaps[birdFrame];
        float dw = bmp.getWidth() * 1.1f, dh = bmp.getHeight() * 1.1f;
        Paint bp = new Paint(); bp.setFilterBitmap(false);
        canvas.drawBitmap(bmp, null, new RectF(-dw / 2, -dh / 2, dw / 2, dh / 2), bp);
        canvas.restore();
    }

    private void drawUI(Canvas canvas) {
        if (gameState == STATE_READY) {
            Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
            tp.setColor(Color.WHITE); tp.setTextSize(64); tp.setTextAlign(Paint.Align.CENTER);
            tp.setTypeface(Typeface.DEFAULT_BOLD); tp.setShadowLayer(4, 2, 2, Color.argb(128, 0, 0, 0));
            Paint to = new Paint(tp); to.setColor(Color.rgb(80, 120, 60));
            to.setStyle(Paint.Style.STROKE); to.setStrokeWidth(5);
            float ty = screenHeight * 0.2f;
            canvas.drawText("Flappy Bird", screenWidth / 2f, ty, to);
            canvas.drawText("Flappy Bird", screenWidth / 2f, ty, tp);

            Paint tap = new Paint(Paint.ANTI_ALIAS_FLAG);
            tap.setColor(Color.WHITE); tap.setTextSize(32); tap.setTextAlign(Paint.Align.CENTER);
            tap.setTypeface(Typeface.DEFAULT_BOLD); tap.setShadowLayer(3, 1, 1, Color.argb(128, 0, 0, 0));
            canvas.drawText("TAP TO PLAY", screenWidth / 2f, screenHeight * 0.65f, tap);

        } else if (gameState == STATE_PLAYING) {
            String s = String.valueOf(score);
            canvas.drawText(s, screenWidth / 2f, screenHeight * 0.12f, scoreOutlinePaint);
            canvas.drawText(s, screenWidth / 2f, screenHeight * 0.12f, scorePaint);

        } else if (gameState == STATE_GAME_OVER) {
            Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG);
            gp.setColor(Color.WHITE); gp.setTextSize(56); gp.setTextAlign(Paint.Align.CENTER);
            gp.setTypeface(Typeface.DEFAULT_BOLD); gp.setShadowLayer(4, 2, 2, Color.argb(128, 0, 0, 0));
            Paint go2 = new Paint(gp); go2.setColor(Color.rgb(180, 60, 40));
            go2.setStyle(Paint.Style.STROKE); go2.setStrokeWidth(4);
            float gy = screenHeight * 0.18f;
            canvas.drawText("Game Over", screenWidth / 2f, gy, go2);
            canvas.drawText("Game Over", screenWidth / 2f, gy, gp);
            if (scoreboardVisible) drawScoreboard(canvas);
        }
    }

    private void drawScoreboard(Canvas canvas) {
        float bW = screenWidth * 0.75f, bH = screenHeight * 0.22f;
        float bX = (screenWidth - bW) / 2, bY = screenHeight * 0.25f;

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG); bg.setColor(Color.rgb(222, 216, 149));
        RectF br = new RectF(bX, bY, bX + bW, bY + bH);
        canvas.drawRoundRect(br, 12, 12, bg);
        Paint bd = new Paint(Paint.ANTI_ALIAS_FLAG); bd.setColor(Color.rgb(80, 60, 30));
        bd.setStyle(Paint.Style.STROKE); bd.setStrokeWidth(5);
        canvas.drawRoundRect(br, 12, 12, bd);

        Paint lp = new Paint(Paint.ANTI_ALIAS_FLAG); lp.setColor(Color.rgb(210, 120, 60));
        lp.setTextSize(28); lp.setTypeface(Typeface.DEFAULT_BOLD);
        canvas.drawText("SCORE", bX + bW * 0.55f, bY + bH * 0.3f, lp);
        canvas.drawText("BEST", bX + bW * 0.55f, bY + bH * 0.7f, lp);

        Paint np = new Paint(Paint.ANTI_ALIAS_FLAG); np.setColor(Color.WHITE);
        np.setTextSize(40); np.setTypeface(Typeface.DEFAULT_BOLD);
        np.setShadowLayer(2, 1, 1, Color.argb(128, 0, 0, 0));
        canvas.drawText(String.valueOf(score), bX + bW * 0.85f - np.measureText(String.valueOf(score)), bY + bH * 0.32f, np);
        canvas.drawText(String.valueOf(bestScore), bX + bW * 0.85f - np.measureText(String.valueOf(bestScore)), bY + bH * 0.72f, np);

        // Medal
        if (score >= 10) {
            int mc = score >= 40 ? Color.rgb(255, 215, 0) : score >= 30 ? Color.rgb(192, 192, 192)
                    : score >= 20 ? Color.rgb(205, 127, 50) : Color.rgb(180, 180, 180);
            Paint mp = new Paint(Paint.ANTI_ALIAS_FLAG); mp.setColor(mc);
            float ms = bH * 0.5f, mx = bX + bW * 0.12f, my = bY + bH * 0.25f;
            canvas.drawCircle(mx + ms / 2, my + ms / 2, ms / 2, mp);
            Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG); sp.setColor(Color.argb(200, 255, 255, 255));
            sp.setTextSize(ms * 0.5f); sp.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("★", mx + ms / 2, my + ms * 0.6f, sp);
        }

        // Play button
        float btnW = bW * 0.5f, btnH = 60, btnX = (screenWidth - btnW) / 2, btnY = bY + bH + 30;
        playButton = new RectF(btnX, btnY, btnX + btnW, btnY + btnH);
        Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG); sh.setColor(Color.rgb(160, 110, 40));
        canvas.drawRoundRect(new RectF(btnX, btnY + 4, btnX + btnW, btnY + btnH + 4), 8, 8, sh);
        Paint bp2 = new Paint(Paint.ANTI_ALIAS_FLAG); bp2.setColor(Color.rgb(224, 164, 68));
        canvas.drawRoundRect(playButton, 8, 8, bp2);
        Paint hl = new Paint(Paint.ANTI_ALIAS_FLAG); hl.setColor(Color.rgb(244, 200, 108));
        canvas.drawRoundRect(new RectF(btnX + 4, btnY + 2, btnX + btnW - 4, btnY + btnH / 2), 6, 6, hl);
        Paint bb = new Paint(Paint.ANTI_ALIAS_FLAG); bb.setColor(Color.rgb(120, 80, 30));
        bb.setStyle(Paint.Style.STROKE); bb.setStrokeWidth(3);
        canvas.drawRoundRect(playButton, 8, 8, bb);
        canvas.drawText("PLAY", screenWidth / 2f, btnY + btnH * 0.65f, buttonTextPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            switch (gameState) {
                case STATE_READY: gameState = STATE_PLAYING; birdVelocity = FLAP_VELOCITY; break;
                case STATE_PLAYING: birdVelocity = FLAP_VELOCITY; break;
                case STATE_GAME_OVER:
                    if (scoreboardVisible && playButton != null &&
                        playButton.contains(event.getX(), event.getY())) {
                        resetGame(); gameState = STATE_READY;
                    }
                    break;
            }
        }
        return true;
    }

    static class Pipe { float x, gapTop, gapBottom; boolean scored; }
}
