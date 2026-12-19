package com.example.meteordodge

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.random.Random

class GameView(context: Context) : View(context) {

    private data class Meteor(
        var x: Float,
        var y: Float,
        var radius: Float,
        var speed: Float
    )

    private data class Orb(
        var x: Float,
        var y: Float,
        var radius: Float,
        var speed: Float
    )

    private data class Star(
        var x: Float,
        var y: Float,
        var size: Float,
        var speed: Float
    )

    private val prefs = context.getSharedPreferences("meteor_dodge_prefs", Context.MODE_PRIVATE)

    // Pędzle do rysowania
    private val shipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00E5FF")
        style = Paint.Style.FILL
    }
    private val shipAccentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFFFFF")
        style = Paint.Style.FILL
    }
    private val meteorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF5252")
        style = Paint.Style.FILL
    }
    private val meteorCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B71C1C")
        style = Paint.Style.FILL
    }
    private val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFD740")
        style = Paint.Style.FILL
    }
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#55FFFFFF")
        style = Paint.Style.FILL
    }
    private val hudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 54f
        typeface = Typeface.DEFAULT_BOLD
    }
    private val overlayPaint = Paint().apply {
        color = Color.parseColor("#B0000000")
    }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 92f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B0BEC5")
        textSize = 46f
        textAlign = Paint.Align.CENTER
    }

    private val shipPath = Path()
    private val meteors = mutableListOf<Meteor>()
    private val orbs = mutableListOf<Orb>()
    private val stars = mutableListOf<Star>()

    private var playerX = 0f
    private var targetX = 0f
    private var playerY = 0f
    private var playerRadius = 42f

    private var score = 0
    private var bestScore = prefs.getInt("best_score", 0)
    private var scoreAccumulator = 0f
    private var meteorSpawnTimer = 0f
    private var orbSpawnTimer = 0f
    private var elapsedTime = 0f

    private var isGameOver = false
    private var isInitialized = false
    private var lastFrameTime = System.nanoTime()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            playerRadius = w * 0.045f
            initStars(w.toFloat(), h.toFloat())
            resetGame()
            isInitialized = true
        }
    }

    private fun initStars(w: Float, h: Float) {
        stars.clear()
        repeat(60) {
            stars.add(
                Star(
                    x = Random.nextFloat() * w,
                    y = Random.nextFloat() * h,
                    size = Random.nextFloat() * 4f + 1.5f,
                    speed = Random.nextFloat() * 140f + 40f
                )
            )
        }
    }

    private fun resetGame() {
        playerX = width / 2f
        targetX = playerX
        playerY = height * 0.82f
        meteors.clear()
        orbs.clear()
        score = 0
        scoreAccumulator = 0f
        meteorSpawnTimer = 0f
        orbSpawnTimer = 0f
        elapsedTime = 0f
        isGameOver = false
        lastFrameTime = System.nanoTime()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val now = System.nanoTime()
        val dt = ((now - lastFrameTime) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
        lastFrameTime = now

        if (isInitialized && !isGameOver) {
            update(dt)
        }

        // Tło kosmosu
        canvas.drawColor(Color.parseColor("#0D1321"))

        // Gwiazdy
        for (star in stars) {
            canvas.drawCircle(star.x, star.y, star.size, starPaint)
        }

        // Złote orby (+5 pkt)
        for (orb in orbs) {
            canvas.drawCircle(orb.x, orb.y, orb.radius, orbPaint)
        }

        // Meteoryty
        for (meteor in meteors) {
            canvas.drawCircle(meteor.x, meteor.y, meteor.radius, meteorPaint)
            canvas.drawCircle(
                meteor.x - meteor.radius * 0.25f,
                meteor.y - meteor.radius * 0.2f,
                meteor.radius * 0.35f,
                meteorCorePaint
            )
        }

        // Statek gracza
        drawShip(canvas)

        // Wynik i rekord
        hudPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("Wynik: $score", 40f, 100f, hudPaint)
        hudPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Rekord: $bestScore", width - 40f, 100f, hudPaint)

        // Ekran końca gry
        if (isGameOver) {
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayPaint)
            canvas.drawText("KONIEC GRY", width / 2f, height * 0.44f, titlePaint)
            canvas.drawText("Wynik: $score", width / 2f, height * 0.52f, subtitlePaint)
            canvas.drawText("Dotknij, aby zagrać ponownie", width / 2f, height * 0.60f, subtitlePaint)
        }

        // Kolejna klatka animacji
        postInvalidateOnAnimation()
    }

    private fun update(dt: Float) {
        val w = width.toFloat()
        val h = height.toFloat()
        elapsedTime += dt

        // Płynne przesuwanie statku w stronę palca
        playerX += (targetX - playerX) * (12f * dt).coerceAtMost(1f)
        playerX = playerX.coerceIn(playerRadius, w - playerRadius)

        // Punkty za przetrwanie
        scoreAccumulator += dt
        if (scoreAccumulator >= 1f) {
            score += 1
            scoreAccumulator -= 1f
        }

        // Tło gwiazd
        for (star in stars) {
            star.y += star.speed * dt
            if (star.y > h) {
                star.y = 0f
                star.x = Random.nextFloat() * w
            }
        }

        // Rosnący poziom trudności
        val difficulty = 1f + elapsedTime * 0.03f
        val spawnInterval = (0.75f / difficulty).coerceAtLeast(0.24f)

        meteorSpawnTimer += dt
        if (meteorSpawnTimer >= spawnInterval) {
            meteorSpawnTimer = 0f
            val r = Random.nextFloat() * (w * 0.045f) + (w * 0.03f)
            meteors.add(
                Meteor(
                    x = Random.nextFloat() * (w - 2 * r) + r,
                    y = -r,
                    radius = r,
                    speed = (Random.nextFloat() * 260f + 320f) * difficulty
                )
            )
        }

        orbSpawnTimer += dt
        if (orbSpawnTimer >= 3.2f) {
            orbSpawnTimer = 0f
            val r = w * 0.025f
            orbs.add(
                Orb(
                    x = Random.nextFloat() * (w - 2 * r) + r,
                    y = -r,
                    radius = r,
                    speed = 300f * difficulty
                )
            )
        }

        // Aktualizacja meteorytów i kolizje
        val meteorIter = meteors.iterator()
        while (meteorIter.hasNext()) {
            val m = meteorIter.next()
            m.y += m.speed * dt
            if (m.y - m.radius > h) {
                meteorIter.remove()
                continue
            }
            val dist = hypot(playerX - m.x, playerY - m.y)
            if (dist < (playerRadius * 0.85f + m.radius * 0.85f)) {
                triggerGameOver()
                return
            }
        }

        // Aktualizacja bonusowych orbów
        val orbIter = orbs.iterator()
        while (orbIter.hasNext()) {
            val o = orbIter.next()
            o.y += o.speed * dt
            if (o.y - o.radius > h) {
                orbIter.remove()
                continue
            }
            val dist = hypot(playerX - o.x, playerY - o.y)
            if (dist < (playerRadius + o.radius)) {
                score += 5
                orbIter.remove()
            }
        }
    }

    private fun drawShip(canvas: Canvas) {
        shipPath.reset()
        shipPath.moveTo(playerX, playerY - playerRadius * 1.3f)
        shipPath.lineTo(playerX + playerRadius, playerY + playerRadius)
        shipPath.lineTo(playerX, playerY + playerRadius * 0.55f)
        shipPath.lineTo(playerX - playerRadius, playerY + playerRadius)
        shipPath.close()
        canvas.drawPath(shipPath, shipPaint)

        // Kokpit
        canvas.drawCircle(playerX, playerY, playerRadius * 0.25f, shipAccentPaint)
    }

    private fun triggerGameOver() {
        isGameOver = true
        if (score > bestScore) {
            bestScore = score
            prefs.edit().putInt("best_score", bestScore).apply()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                if (isGameOver) {
                    resetGame()
                } else {
                    targetX = event.x
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (!isGameOver) {
                    targetX = event.x
                }
            }
        }
        return true
    }
}
