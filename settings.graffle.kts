        if (hz.x - hz.radius < 0f) {
            hz.x = hz.radius; hz.vx = abs(hz.vx); sound.playBounce()
        }
        if (hz.x + hz.radius > screenW) {
            hz.x = screenW - hz.radius; hz.vx = -abs(hz.vx); sound.playBounce()
        }
        if (hz.y - hz.radius < hudHeight) {
            hz.y = hudHeight + hz.radius; hz.vy = abs(hz.vy); sound.playBounce()
        }
        if (hz.y + hz.radius > screenH) {
            hz.y = screenH - hz.radius; hz.vy = -abs(hz.vy); sound.playBounce()
        }
    }

    private fun collidesWithPlayer(hz: Hazard): Boolean {
        if (hz.shape == Hazard.SHAPE_RECT) {
            val nx = player.x.coerceIn(hz.x - hz.halfW, hz.x + hz.halfW)
            val ny = player.y.coerceIn(hz.y - hz.halfH, hz.y + hz.halfH)
            val dx = player.x - nx
            val dy = player.y - ny
            return dx * dx + dy * dy < player.radius * player.radius
        }
        val dx = player.x - hz.x
        val dy = player.y - hz.y
        val rr = player.radius + hz.radius * 0.9f
        return dx * dx + dy * dy < rr * rr
    }

    private fun spawnHazard() {
        val roll = Random.nextFloat()
        when {
            roll < 0.32f -> spawnFalling()
            roll < 0.55f -> spawnRolling()
            roll < 0.72f -> spawnBouncing()
            roll < 0.86f -> if (zonesEnabled) spawnZone() else spawnFalling()
            else -> spawnWall()
        }
    }

    private fun spawnFalling() {
        val baseR = min(screenW, screenH) * 0.045f
        val r = baseR * (0.8f + Random.nextFloat() * 0.5f)
        val x = r + Random.nextFloat() * (screenW - 2 * r)
        val isBomb = Random.nextFloat() < 0.4f
        val type = if (isBomb) Hazard.TYPE_BOMB else Hazard.TYPE_ANVIL
        val vy = (200f + Random.nextFloat() * 200f + difficulty * 80f) * speedMul
        val hz = Hazard(x, hudHeight - r, 0f, vy, r, type)
        hz.gravity = 900f + difficulty * 90f
        hz.rotSpeed = (Random.nextFloat() - 0.5f) * 4f
        hz.lifetime = 8f
        hazards.add(hz)
        sound.playSpawn()
    }

    private fun spawnRolling() {
        val r = min(screenW, screenH) * 0.05f
        val fromLeft = Random.nextBoolean()
        val y = hudHeight + r + Random.nextFloat() * (screenH - hudHeight - 2 * r)
        val sp = (400f + Random.nextFloat() * 200f + difficulty * 60f) * speedMul
        val hz = Hazard(
            x = if (fromLeft) -r else screenW + r,
            y = y, vx = if (fromLeft) sp else -sp, vy = 0f,
            radius = r, type = Hazard.TYPE_ROLLING_BOMB
        )
        hz.rotSpeed = if (fromLeft) 6f else -6f
        hz.lifetime = 12f
        hazards.add(hz)
        sound.playSpawn()
    }

    private fun spawnBouncing() {
        val r = min(screenW, screenH) * 0.045f
        val x = r + Random.nextFloat() * (screenW - 2 * r)
        val y = hudHeight + r + Random.nextFloat() * (screenH - hudHeight - 2 * r)
        val ang = Random.nextFloat() * 6.28f
        val sp = (350f + difficulty * 40f) * speedMul
        val hz = Hazard(x, y, cos(ang) * sp, sin(ang) * sp, r, Hazard.TYPE_BOUNCING_BALL)
        hz.lifetime = 9f
        hazards.add(hz)
        sound.playSpawn()
    }

    private fun spawnZone() {
        val r = min(screenW, screenH) * (0.09f + Random.nextFloat() * 0.04f)
        val x = r + Random.nextFloat() * (screenW - 2 * r)
        val y = hudHeight + r + Random.nextFloat() * (screenH - hudHeight - 2 * r)
        val type = if (Random.nextFloat() < 0.5f) DangerZone.TYPE_HOLE else DangerZone.TYPE_SPIKE
        val life = if (type == DangerZone.TYPE_HOLE) 4f + Random.nextFloat() * 2f else 6f
        zones.add(DangerZone(x, y, r, type, life))
        sound.playSpawn()
    }

    private fun spawnWall() {
        val horizontal = Random.nextBoolean()
        val th = min(screenW, screenH) * 0.08f
        val sp = (250f + difficulty * 40f) * speedMul
        if (horizontal) {
            val y = hudHeight + th + Random.nextFloat() * (screenH - hudHeight - 2 * th)
            val fromLeft = Random.nextBoolean()
            val hz = Hazard(
                x = if (fromLeft) -screenW * 0.6f else screenW + screenW * 0.6f,
                y = y, vx = if (fromLeft) sp else -sp, vy = 0f,
                radius = 0f, type = Hazard.TYPE_WALL
            )
            hz.shape = Hazard.SHAPE_RECT
            hz.halfW = screenW * 0.5f
            hz.halfH = th * 0.5f
            hz.lifetime = 4f
            hazards.add(hz)
        } else {
            val x = th + Random.nextFloat() * (screenW - 2 * th)
            val fromTop = Random.nextBoolean()
            val hz = Hazard(
                x = x, y = if (fromTop) -screenH * 0.5f else screenH + screenH * 0.5f,
                vx = 0f, vy = if (fromTop) sp else -sp,
                radius = 0f, type = Hazard.TYPE_WALL
            )
            hz.shape = Hazard.SHAPE_RECT
            hz.halfW = th * 0.5f
            hz.halfH = screenH * 0.5f
            hz.lifetime = 4f
            hazards.add(hz)
        }
        sound.playSpawn()
    }

    private fun triggerEvent() {
        val events = listOf("EARTHQUAKE", "BLACKOUT", "INVERT CONTROLS",
            "SPEED BOOST", "METEOR SHOWER", "FREEZE TIME")
        val pick = events.random()
        eventTimer = 5f
        when (pick) {
            "EARTHQUAKE" -> { shakeTime = 2.5f; shakeMag = 40f }
            "BLACKOUT" -> darknessUntil = elapsed + 5f
            "INVERT CONTROLS" -> invertControls = true
            "SPEED BOOST" -> speedBoostUntil = elapsed + 5f
            "METEOR SHOWER" -> repeat(5) { spawnFalling() }
            "FREEZE TIME" -> freezeUntil = elapsed + 3f
        }
        sound.playEvent()
        addPopup("⚡ $pick ⚡")
    }

    private fun addPopup(text: String) {
        effects.add(Effect(screenW / 2f, screenH * 0.4f, Effect.TYPE_POPUP).apply {
            lifetime = 1.4f
            popupText = text
        })
    }

    private fun startGame(daily: Boolean = false) {
        hazards.clear(); zones.clear(); effects.clear()
        joystick.end(); joyPointerId = -1
        isDailyChallenge = daily
        currentModifier = if (daily) progression.getTodayModifier() else Modifier.NORMAL
        spawnMul = 1f; speedMul = 1f
        zonesEnabled = true; smallArena = false
        suddenDeath = false; eventsEnabled = true
        when (currentModifier) {
            Modifier.DOUBLE_SPAWN -> spawnMul = 0.5f
            Modifier.FAST_HAZARDS -> speedMul = 1.4f
            Modifier.NO_ZONES -> zonesEnabled = false
            Modifier.SMALL_ARENA -> smallArena = true
            Modifier.SUDDEN_DEATH -> suddenDeath = true
            Modifier.NO_EVENTS -> eventsEnabled = false
            else -> {}
        }
        val baseR = min(screenW, screenH) * 0.055f * charSizes[selectedChar]
        player.reset(screenW / 2f, screenH * 0.65f, baseR)
        timeLeft = 60f; elapsed = 0f; score = 0
        difficulty = if (suddenDeath) 5 else 1
        dodges = 0; spawnTimer = 0.8f; eventTimer = 0f; nextEventAt = 8f
        invertControls = false; darknessUntil = 0f; speedBoostUntil = 0f; freezeUntil = 0f
        shakeTime = 0f; shakeMag = 0f
        state = State.PLAYING
        sound.playClick()
    }

    private fun gameOver() {
        if (state != State.PLAYING) return
        player.alive = false
        player.expression = 3
        state = State.GAMEOVER
        sound.playLose()
        finalizeGame()
        effects.add(Effect(player.x, player.y, Effect.TYPE_EXPLOSION).apply { lifetime = 0.8f })
    }

    private fun winGame() {
        if (state != State.PLAYING) return
        score += 1000
        player.expression = 2
        state = State.WIN
        sound.playWin()
        finalizeGame()
    }

    private fun finalizeGame() {
        if (score > highScore) {
            highScore = score
            prefs.edit().putInt("highscore", highScore).apply()
        }
        val preAchievements = progression.getAchievements().filter { it.unlocked }.map { it.title }.toSet()
        val preLevel = progression.getLevel()
        var xp = score / 100
        if (state == State.WIN) xp += 50
        if (isDailyChallenge) {
            val alreadyPlayed = progression.hasPlayedToday()
            progression.recordDailyPlay()
            if (!alreadyPlayed) {
                xp += 100
                xp += minOf(progression.getStreak(), 10) * 10
            }
        }
        lastXP = xp
        progression.recordGame(score, dodges, state == State.WIN, xp)
        lastLevelUp = progression.getLevel() > preLevel
        val postAchievements = progression.getAchievements().filter { it.unlocked }.map { it.title }.toSet()
        lastAchievementsNew = progression.getAchievements()
            .filter { it.unlocked && it.title !in preAchievements }
    }

    fun pauseIfPlaying() {
        if (state == State.PLAYING) {
            state = State.PAUSED
            joystick.end(); joyPointerId = -1
        }
    }

    fun handleBack(): Boolean {
        return when (state) {
            State.PLAYING -> { state = State.PAUSED; true }
            State.PAUSED -> { state = State.MENU; true }
            State.CHAR_SELECT -> { state = State.MENU; true }
            State.GAMEOVER, State.WIN -> { state = State.MENU; true }
            State.MENU -> false
        }
    }

    fun destroyGame() {
        running = false
        try { thread?.join(1500) } catch (_: InterruptedException) {}
        sound.release()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        val idx = event.actionIndex
        val id = event.getPointerId(idx)
        val x = event.getX(idx)
        val y = event.getY(idx)
        when (state) {
            State.MENU -> handleMenuTouch(action, x, y)
            State.CHAR_SELECT -> handleCharTouch(action, x, y)
            State.PLAYING -> handlePlayingTouch(event, action, id, idx)
            State.PAUSED -> handlePausedTouch(action, x, y)
            State.GAMEOVER, State.WIN -> handleOverTouch(action, x, y)
        }
        return true
    }

    private fun handleMenuTouch(action: Int, x: Float, y: Float) {
        if (action != MotionEvent.ACTION_DOWN) return
        if (btnPlay.contains(x, y)) { startGame(false); return }
        if (btnDaily.contains(x, y)) { startGame(true); return }
        if (btnChars.contains(x, y)) { state = State.CHAR_SELECT; sound.playClick(); return }
        if (btnMute.contains(x, y)) {
            sound.muted = !sound.muted
            prefs.edit().putBoolean("muted", sound.muted).apply()
            if (!sound.muted) sound.playClick()
        }
    }

    private fun handleCharTouch(action: Int, x: Float, y: Float) {
        if (action != MotionEvent.ACTION_DOWN) return
        if (btnBack.contains(x, y)) { state = State.MENU; sound.playClick(); return }
        for (i in 0..4) {
            if (charRects[i].contains(x, y)) { selectChar(i); return }
        }
    }

    private fun selectChar(i: Int) {
        if (!progression.isCharacterUnlocked(i)) {
            post {
                android.widget.Toast.makeText(
                    context, "Locked: ${progression.getUnlockRequirement(i)}",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
            return
        }
        selectedChar = i
        prefs.edit().putInt("char", i).apply()
        sound.playClick()
    }

    private fun handlePlayingTouch(event: MotionEvent, action: Int, id: Int, idx: Int) {
        when (action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (btnPause.contains(event.getX(idx), event.getY(idx))) {
                    state = State.PAUSED
                    joystick.end(); joyPointerId = -1
                    sound.playClick()
                    return
                }
                if (joyPointerId == -1) {
                    joyPointerId = id
                    joystick.radius = screenW * 0.15f
                    joystick.start(event.getX(idx), event.getY(idx))
                }
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    if (event.getPointerId(i) == joyPointerId) {
                        joystick.move(event.getX(i), event.getY(i))
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                if (id == joyPointerId) {
                    joystick.end(); joyPointerId = -1
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                joystick.end(); joyPointerId = -1
            }
        }
    }

    private fun handlePausedTouch(action: Int, x: Float, y: Float) {
        if (action != MotionEvent.ACTION_DOWN) return
        if (btnResume.contains(x, y)) { state = State.PLAYING; sound.playClick() }
        else if (btnMenu.contains(x, y)) { state = State.MENU; sound.playClick() }
    }

    private fun handleOverTouch(action: Int, x: Float, y: Float) {
        if (action != MotionEvent.ACTION_DOWN) return
        if (btnRestart.contains(x, y)) { startGame(isDailyChallenge); return }
        if (btnMenu.contains(x, y)) { state = State.MENU; sound.playClick() }
    }

    private fun render() {
        var canvas: Canvas? = null
        try {
            canvas = holder.lockCanvas() ?: return
            drawScene(canvas)
        } finally {
            if (canvas != null) {
                try { holder.unlockCanvasAndPost(canvas) } catch (_: Exception) {}
            }
        }
    }

    private fun drawScene(canvas: Canvas) {
        var sx = 0f; var sy = 0f
        if (shakeTime > 0f) {
            sx = (Random.nextFloat() - 0.5f) * shakeMag
            sy = (Random.nextFloat() - 0.5f) * shakeMag
        }
        canvas.save()
        canvas.translate(sx, sy)
        canvas.drawColor(0xFF1A1A2E.toInt())
        when (state) {
            State.MENU -> drawMenu(canvas)
            State.CHAR_SELECT -> drawCharSelect(canvas)
            State.PLAYING -> drawPlaying(canvas)
            State.PAUSED -> { drawPlaying(canvas); drawPaused(canvas) }
            State.GAMEOVER -> { drawPlaying(canvas); drawGameOver(canvas) }
            State.WIN -> { drawPlaying(canvas); drawWin(canvas) }
        }
        canvas.restore()
    }

    private fun drawMenu(canvas: Canvas) {
        val w = screenW.toFloat()
        val h = screenH.toFloat()
        textPaint.color = 0xFF00D9FF.toInt()
        textPaint.textSize = h * 0.025f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("LEVEL ${progression.getLevel()}", w / 2, h * 0.045f, textPaint)
        val barW = w * 0.6f; val barH = h * 0.012f
        val barX = (w - barW) / 2f; val barY = h * 0.06f
        paint.color = 0xFF2A2A4A.toInt()
        canvas.drawRoundRect(barX, barY, barX + barW, barY + barH, barH / 2, barH / 2, paint)
        val progress = progression.getXPInLevel() / 1000f
        paint.color = 0xFF00D9FF.toInt()
        canvas.drawRoundRect(barX, barY, barX + barW * progress, barY + barH, barH / 2, barH / 2, paint)

        textPaint.color = 0xFFFFD93D.toInt()
        textPaint.textSize = h * 0.075f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("CHAOS ROOM", w / 2, h * 0.13f, textPaint)
        textPaint.color = 0xFFFFFFFF.toInt()
        textPaint.textSize = h * 0.024f
        textPaint.typeface = Typeface.DEFAULT
        canvas.drawText("60 Seconds to Survive", w / 2, h * 0.17f, textPaint)
        textPaint.color = 0xFFFFD93D.toInt()
        textPaint.textSize = h * 0.028f
        canvas.drawText("HIGH SCORE: $highScore", w / 2, h * 0.22f, textPaint)
        val streak = progression.getStreak()
        textPaint.color = 0xFFFF5757.toInt()
        textPaint.textSize = h * 0.024f
        canvas.drawText("🔥 STREAK: $streak day${if (streak != 1) "s" else ""}", w / 2, h * 0.25f, textPaint)

        drawPlayerAt(canvas, w / 2, h * 0.38f, h * 0.07f, selectedChar, 0f, 0f, 0)
        drawButton(canvas, btnPlay, "▶  PLAY")
        val dailyMod = progression.getTodayModifier()
        val dailyDone = progression.hasPlayedToday()
        val dailyLabel = if (dailyDone) "✓ DAILY: ${dailyMod.displayName}"
                         else "★ DAILY: ${dailyMod.displayName}"
        drawButton(canvas, btnDaily, dailyLabel,
            if (dailyDone) 0xFF447744.toInt() else 0xFF7B4DFF.toInt())
        drawButton(canvas, btnChars, "CHARACTERS")
        drawMuteButton(canvas)
        textPaint.color = 0x88FFFFFF.toInt()
        textPaint.textSize = h * 0.02f
        canvas.drawText("Survive 60 seconds in a room of chaos", w / 2, h - 40f, textPaint)
    }

    private fun drawCharSelect(canvas: Canvas) {
        val w = screenW.toFloat()
        val h = screenH.toFloat()
        textPaint.color = 0xFFFFD93D.toInt()
        textPaint.textSize = h * 0.05f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("CHOOSE YOUR HERO", w / 2, h * 0.14f, textPaint)
        for (i in 0..4) {
            val r = charRects[i]
            val unlocked = progression.isCharacterUnlocked(i)
            val selected = selectedChar == i
            paint.color = when {
                selected -> 0xFF2A2A5E.toInt()
                unlocked -> 0xFF1F1F3A.toInt()
                else -> 0xFF15151F.toInt()
            }
            canvas.drawRoundRect(r, 20f, 20f, paint)
            if (selected) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 5f
                paint.color = 0xFFFFD93D.toInt()
                canvas.drawRoundRect(r, 20f, 20f, paint)
                paint.style = Paint.Style.FILL
            }
            val cx = r.centerX(); val cy = r.centerY()
            if (unlocked) {
                drawPlayerAt(canvas, cx, cy - r.height() * 0.20f, r.width() * 0.22f, i, 0f, 0f, 0)
            } else {
                paint.color = 0xFF333344.toInt()
                canvas.drawCircle(cx, cy - r.height() * 0.20f, r.width() * 0.22f, paint)
                textPaint.color = 0xFF666677.toInt()
                textPaint.textSize = r.width() * 0.35f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText("🔒", cx, cy - r.height() * 0.10f, textPaint)
            }
            textPaint.color = if (unlocked) 0xFFFFFFFF.toInt() else 0xFF666677.toInt()
            textPaint.textSize = r.height() * 0.10f
            textPaint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText(charNames[i], cx, cy + r.height() * 0.14f, textPaint)
            textPaint.textSize = r.height() * 0.06f
            textPaint.typeface = Typeface.DEFAULT
            textPaint.color = if (unlocked) 0xFFAAAAAA.toInt() else 0xFF666677.toInt()
            val desc = if (unlocked) charDesc[i] else progression.getUnlockRequirement(i)
            canvas.drawText(desc, cx, cy + r.height() * 0.26f, textPaint)
        }
        drawButton(canvas, btnBack, "← BACK")
    }

    private fun drawPlaying(canvas: Canvas) {
        val w = screenW.toFloat()
        val h = screenH.toFloat()
        if (elapsed < freezeUntil) {
            paint.color = 0x2200FFFF
            canvas.drawRect(0f, hudHeight, w, h, paint)
        }
        paint.color = 0xFF2C2C54.toInt()
        paint.strokeWidth = 1f
        val grid = h * 0.06f
        var gx = 0f
        while (gx < w) { canvas.drawLine(gx, hudHeight, gx, h, paint); gx += grid }
        var gy = hudHeight
        while (gy < h) { canvas.drawLine(0f, gy, w, gy, paint); gy += grid }

        if (smallArena) {
            paint.color = 0xFFE63946.toInt()
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 8f
            val mx = w * 0.18f
            val mt = hudHeight + (h - hudHeight) * 0.18f
            val mb = h - (h - hudHeight) * 0.10f
            canvas.drawRect(mx, mt, w - mx, mb, paint)
            paint.style = Paint.Style.FILL
        }
        for (z in zones) drawDangerZone(canvas, z)
        for (hz in hazards) drawHazard(canvas, hz)
        if (player.alive) {
            val expr = if (nearDanger()) 1 else 0
            drawPlayerAt(canvas, player.x, player.y, player.radius,
                selectedChar, player.vx, player.vy, expr)
        }
        for (e in effects) drawEffect(canvas, e)
        drawHUD(canvas)
        if (joystick.active) drawJoystick(canvas)
        drawPauseButton(canvas)

        if (elapsed < darknessUntil) {
            val shader = RadialGradient(
                player.x, player.y, h * 0.35f,
                intArrayOf(0x00000000, 0xFF000000.toInt()),
                floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
            )
            paint.shader = shader
            canvas.drawRect(0f, hudHeight, w, h, paint)
            paint.shader = null
        }
    }

    private fun nearDanger(): Boolean {
        for (hz in hazards) {
            if (hypot(player.x - hz.x, player.y - hz.y) < hz.radius + player.radius * 4f) return true
        }
        return false
    }

    private fun drawHUD(canvas: Canvas) {
        val w = screenW.toFloat()
        paint.color = 0xFF15152A.toInt()
        canvas.drawRect(0f, 0f, w, hudHeight, paint)
        val t = timeLeft.coerceAtLeast(0f)
        textPaint.color = if (t < 10f) 0xFFFF5757.toInt() else 0xFFFFFFFF.toInt()
        textPaint.textSize = hudHeight * 0.42f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("%.1f".format(t), w * 0.22f, hudHeight * 0.55f, textPaint)
        textPaint.color = 0xFFFFD93D.toInt()
        textPaint.textSize = hudHeight * 0.30f
        canvas.drawText("SCORE $score", w * 0.60f, hudHeight * 0.38f, textPaint)
        textPaint.color = 0xFF00D9FF.toInt()
        textPaint.textSize = hudHeight * 0.22f
        canvas.drawText("LV $difficulty", w * 0.60f, hudHeight * 0.72f, textPaint)
        if (isDailyChallenge) {
            textPaint.color = 0xFF7B4DFF.toInt()
            textPaint.textSize = hudHeight * 0.18f
            canvas.drawText("★ ${currentModifier.displayName}", w * 0.22f, hudHeight * 0.85f, textPaint)
        }
    }

    private fun drawJoystick(canvas: Canvas) {
        paint.color = 0x44FFFFFF
        canvas.drawCircle(joystick.baseX, joystick.baseY, joystick.radius, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        paint.color = 0x88FFFFFF
        canvas.drawCircle(joystick.baseX, joystick.baseY, joystick.radius, paint)
        paint.style = Paint.Style.FILL
        paint.color = 0xAAFFD93D.toInt()
        canvas.drawCircle(joystick.knobX, joystick.knobY, joystick.radius * 0.4f, paint)
    }

    private fun drawPauseButton(canvas: Canvas) {
        paint.color = 0xAA000000.toInt()
        canvas.drawRoundRect(btnPause, 16f, 16f, paint)
        paint.color = 0xFFFFFFFF.toInt()
        val cx = btnPause.centerX(); val cy = btnPause.centerY()
        val bw = btnPause.width() * 0.12f; val bh = btnPause.height() * 0.4f
        canvas.drawRect(cx - bw * 2, cy - bh / 2, cx - bw, cy + bh / 2, paint)
        canvas.drawRect(cx + bw, cy - bh / 2, cx + bw * 2, cy + bh / 2, paint)
    }

    private fun drawDangerZone(canvas: Canvas, z: DangerZone) {
        when (z.type) {
            DangerZone.TYPE_HOLE -> {
                paint.color = 0xFF0A0A15.toInt()
                canvas.drawCircle(z.x, z.y, z.radius, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 4f
                paint.color = 0xFF444455.toInt()
                canvas.drawCircle(z.x, z.y, z.radius, paint)
                paint.style = Paint.Style.FILL
                if (z.dangerous) {
                    paint.color = 0x33FF0000
                    canvas.drawCircle(z.x, z.y, z.radius * 0.7f, paint)
                }
            }
            DangerZone.TYPE_SPIKE -> {
                paint.color = 0xFF444455.toInt()
                canvas.drawCircle(z.x, z.y, z.radius, paint)
                if (z.dangerous) {
                    paint.color = 0xFFE0E0E0.toInt()
                    val spikes = 8
                    for (i in 0 until spikes) {
                        val ang = (i * 2 * Math.PI / spikes).toFloat()
                        val x1 = z.x + cos(ang) * z.radius * 0.5f
                        val y1 = z.y + sin(ang) * z.radius * 0.5f
                        val x2 = z.x + cos(ang) * z.radius * 1.3f
                        val y2 = z.y + sin(ang) * z.radius * 1.3f
                        canvas.drawLine(x1, y1, x2, y2, paint)
                    }
                    paint.color = 0xFFFF5757.toInt()
                    canvas.drawCircle(z.x, z.y, z.radius * 0.3f, paint)
                }
            }
        }
    }

    private fun drawHazard(canvas: Canvas, hz: Hazard) {
        when (hz.type) {
            Hazard.TYPE_BOMB -> {
                paint.color = 0xFF1A1A1A.toInt()
                canvas.drawCircle(hz.x, hz.y, hz.radius, paint)
                paint.color = 0xFFFFD93D.toInt()
                canvas.drawCircle(hz.x, hz.y - hz.radius * 0.9f, hz.radius * 0.25f, paint)
                paint.color = 0x44FFFFFF
                canvas.drawCircle(hz.x - hz.radius * 0.3f, hz.y - hz.radius * 0.3f, hz.radius * 0.3f, paint)
            }
            Hazard.TYPE_ANVIL -> {
                paint.color = 0xFF6C757D.toInt()
                canvas.drawRect(hz.x - hz.radius, hz.y - hz.radius * 0.6f,
                    hz.x + hz.radius, hz.y + hz.radius * 0.6f, paint)
                paint.color = 0xFF555555.toInt()
                canvas.drawRect(hz.x - hz.radius * 0.7f, hz.y + hz.radius * 0.6f,
                    hz.x + hz.radius * 0.7f, hz.y + hz.radius, paint)
            }
            Hazard.TYPE_CRATE -> {
                paint.color = 0xFFB5651D.toInt()
                canvas.drawRect(hz.x - hz.radius, hz.y - hz.radius,
                    hz.x + hz.radius, hz.y + hz.radius, paint)
                paint.color = 0xFF8B4513.toInt()
                paint.strokeWidth = 4f
                canvas.drawLine(hz.x - hz.radius, hz.y - hz.radius,
                    hz.x + hz.radius, hz.y + hz.radius, paint)
                canvas.drawLine(hz.x + hz.radius, hz.y - hz.radius,
                    hz.x - hz.radius, hz.y + hz.radius, paint)
            }
            Hazard.TYPE_ROLLING_BOMB -> {
                canvas.save()
                canvas.rotate((hz.rotation * 180 / Math.PI).toFloat(), hz.x, hz.y)
                paint.color = 0xFF1A1A1A.toInt()
                canvas.drawCircle(hz.x, hz.y, hz.radius, paint)
                paint.color = 0xFFFFD93D.toInt()
                canvas.drawCircle(hz.x, hz.y - hz.radius * 0.9f, hz.radius * 0.25f, paint)
                paint.color = 0x44FFFFFF
                canvas.drawCircle(hz.x - hz.radius * 0.3f, hz.y - hz.radius * 0.3f, hz.radius * 0.3f, paint)
                canvas.restore()
            }
            Hazard.TYPE_BOUNCING_BALL -> {
                paint.color = 0xFF9D4EDD.toInt()
                canvas.drawCircle(hz.x, hz.y, hz.radius, paint)
                paint.color = 0x66FFFFFF
                canvas.drawCircle(hz.x - hz.radius * 0.3f, hz.y - hz.radius * 0.3f, hz.radius * 0.4f, paint)
            }
            Hazard.TYPE_WALL -> {
                paint.color = 0xFF555577.toInt()
                canvas.drawRect(hz.x - hz.halfW, hz.y - hz.halfH,
                    hz.x + hz.halfW, hz.y + hz.halfH, paint)
                paint.color = 0xFF333355.toInt()
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 4f
                canvas.drawRect(hz.x - hz.halfW, hz.y - hz.halfH,
                    hz.x + hz.halfW, hz.y + hz.halfH, paint)
                paint.style = Paint.Style.FILL
            }
        }
    }

    private fun drawPlayerAt(
        canvas: Canvas, cx: Float, cy: Float, r: Float,
        charIndex: Int, vx: Float, vy: Float, expression: Int = 0
    ) {
        paint.color = 0x44000000
        canvas.drawOval(cx - r * 0.9f, cy + r * 0.8f, cx + r * 0.9f, cy + r * 1.15f, paint)
        paint.color = charColors[charIndex.coerceIn(0, 4)]
        canvas.drawCircle(cx, cy, r, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = r * 0.08f
        paint.color = 0xFF1A1A2E.toInt()
        canvas.drawCircle(cx, cy, r, paint)
        paint.style = Paint.Style.FILL
        val eyeR = r * 0.20f
        val eyeOff = r * 0.32f
        val eyeY = cy - r * 0.15f
        when (expression) {
            0, 2 -> {
                paint.color = 0xFFFFFFFF.toInt()
                canvas.drawCircle(cx - eyeOff, eyeY, eyeR, paint)
                canvas.drawCircle(cx + eyeOff, eyeY, eyeR, paint)
                paint.color = 0xFF000000.toInt()
                canvas.drawCircle(cx - eyeOff, eyeY + eyeR * 0.15f, eyeR * 0.45f, paint)
                canvas.drawCircle(cx + eyeOff, eyeY + eyeR * 0.15f, eyeR * 0.45f, paint)
            }
            1 -> {
                paint.color = 0xFFFFFFFF.toInt()
                canvas.drawCircle(cx - eyeOff, eyeY, eyeR * 1.3f, paint)
                canvas.drawCircle(cx + eyeOff, eyeY, eyeR * 1.3f, paint)
                paint.color = 0xFF000000.toInt()
                canvas.drawCircle(cx - eyeOff, eyeY, eyeR * 0.35f, paint)
                canvas.drawCircle(cx + eyeOff, eyeY, eyeR * 0.35f, paint)
            }
            3 -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = r * 0.09f
                paint.color = 0xFF000000.toInt()
                val s = eyeR
                canvas.drawLine(cx - eyeOff - s, eyeY - s, cx - eyeOff + s, eyeY + s, paint)
                canvas.drawLine(cx - eyeOff + s, eyeY - s, cx - eyeOff - s, eyeY + s, paint)
                canvas.drawLine(cx + eyeOff - s, eyeY - s, cx + eyeOff + s, eyeY + s, paint)
                canvas.drawLine(cx + eyeOff + s, eyeY - s, cx + eyeOff - s, eyeY + s, paint)
                paint.style = Paint.Style.FILL
            }
        }
        val mouthY = cy + r * 0.40f
        paint.color = 0xFF000000.toInt()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = r * 0.08f
        val mr = RectF(cx - r * 0.3f, mouthY - r * 0.15f, cx + r * 0.3f, mouthY + r * 0.15f)
        when (expression) {
            2 -> canvas.drawArc(mr, 0f, 180f, false, paint)
            1, 3 -> canvas.drawArc(mr, 0f, 180f, false, paint)
            else -> canvas.drawArc(mr, 20f, 140f, false, paint)
        }
        paint.style = Paint.Style.FILL
    }

    private fun drawEffect(canvas: Canvas, e: Effect) {
        val t = e.age / e.lifetime
        when (e.type) {
            Effect.TYPE_EXPLOSION -> {
                paint.color = ((1f - t) * 255).toInt().coerceIn(0, 255) shl 24 or 0xFF5757
                canvas.drawCircle(e.x, e.y, t * 200f, paint)
                paint.color = ((1f - t) * 255).toInt().coerceIn(0, 255) shl 24 or 0xFFD93D
                canvas.drawCircle(e.x, e.y, t * 120f, paint)
            }
            Effect.TYPE_SHOCKWAVE -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 6f * (1f - t) + 2f
                paint.color = ((1f - t) * 255).toInt().coerceIn(0, 255) shl 24 or 0x00D9FF
                canvas.drawCircle(e.x, e.y, t * 400f, paint)
                paint.style = Paint.Style.FILL
            }
            Effect.TYPE_POPUP -> {
                textPaint.color = ((1f - t) * 255).toInt().coerceIn(0, 255) shl 24 or 0xFFD93D
                textPaint.textSize = screenH * 0.05f
                textPaint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText(e.popupText, e.x, e.y - t * 100f, textPaint)
            }
        }
    }

    private fun drawPaused(canvas: Canvas) {
        val w = screenW.toFloat(); val h = screenH.toFloat()
        paint.color = 0xBB000000.toInt()
        canvas.drawRect(0f, 0f, w, h, paint)
        textPaint.color = 0xFFFFD93D.toInt()
        textPaint.textSize = h * 0.07f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("PAUSED", w / 2, h * 0.28f, textPaint)
        textPaint.color = 0xFFFFFFFF.toInt()
        textPaint.textSize = h * 0.028f
        canvas.drawText("TIME: %.1fs  SCORE: $score".format(timeLeft), w / 2, h * 0.35f, textPaint)
        drawButton(canvas, btnResume, "▶  RESUME")
        drawButton(canvas, btnMenu, "◄  MENU")
    }

    private fun drawGameOver(canvas: Canvas) {
        val w = screenW.toFloat(); val h = screenH.toFloat()
        paint.color = 0xCC000000.toInt()
        canvas.drawRect(0f, 0f, w, h, paint)
        textPaint.color = 0xFFFF5757.toInt()
        textPaint.textSize = h * 0.075f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("GAME OVER", w / 2, h * 0.18f, textPaint)
        textPaint.color = 0xFFFFD93D.toInt()
        textPaint.textSize = h * 0.05f
        canvas.drawText("SCORE $score", w / 2, h * 0.26f, textPaint)
        textPaint.color = 0xFFFFFFFF.toInt()
        textPaint.textSize = h * 0.025f
        canvas.drawText("TIME: %.1fs".format(elapsed), w / 2, h * 0.30f, textPaint)
        if (score >= highScore && score > 0) {
            textPaint.color = 0xFF00FF88.toInt()
            textPaint.textSize = h * 0.03f
            canvas.drawText("★ NEW HIGH SCORE ★", w / 2, h * 0.335f, textPaint)
        }
        textPaint.color = 0xFF00D9FF.toInt()
        textPaint.textSize = h * 0.032f
        canvas.drawText("+$lastXP XP", w / 2, h * 0.38f, textPaint)
        if (lastLevelUp) {
            textPaint.color = 0xFFFFD93D.toInt()
            textPaint.textSize = h * 0.035f
            canvas.drawText("⚡ LEVEL UP! → Lv.${progression.getLevel()} ⚡", w / 2, h * 0.42f, textPaint)
        }
        if (lastAchievementsNew.isNotEmpty()) {
            textPaint.color = 0xFFFFD93D.toInt()
            textPaint.textSize = h * 0.025f
            var y = h * 0.46f
            for (a in lastAchievementsNew.take(3)) {
                canvas.drawText("🏆 ${a.title}", w / 2, y, textPaint)
                y += h * 0.03f
            }
        }
        val streak = progression.getStreak()
        if (streak > 0) {
            textPaint.color = 0xFFFF5757.toInt()
            textPaint.textSize = h * 0.025f
            canvas.drawText("🔥 Streak: $streak day${if (streak != 1) "s" else ""}", w / 2, h * 0.58f, textPaint)
        }
        drawButton(canvas, btnRestart, "↻  RETRY")
        drawButton(canvas, btnMenu, "◄  MENU")
    }

    private fun drawWin(canvas: Canvas) {
        val w = screenW.toFloat(); val h = screenH.toFloat()
        paint.color = 0xCC000000.toInt()
        canvas.drawRect(0f, 0f, w, h, paint)
        textPaint.color = 0xFF00FF88.toInt()
        textPaint.textSize = h * 0.075f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("YOU SURVIVED!", w / 2, h * 0.20f, textPaint)
        textPaint.color = 0xFFFFD93D.toInt()
        textPaint.textSize = h * 0.055f
        canvas.drawText("SCORE $score", w / 2, h * 0.30f, textPaint)
        textPaint.color = 0xFF00D9FF.toInt()
        textPaint.textSize = h * 0.032f
        canvas.drawText("+$lastXP XP", w / 2, h * 0.37f, textPaint)
        if (lastLevelUp) {
            textPaint.color = 0xFFFFD93D.toInt()
            textPaint.textSize = h * 0.035f
            canvas.drawText("⚡ LEVEL UP! → Lv.${progression.getLevel()} ⚡", w / 2, h * 0.42f, textPaint)
        }
        if (lastAchievementsNew.isNotEmpty()) {
            var y = h * 0.46f
            textPaint.color = 0xFFFFD93D.toInt()
            textPaint.textSize = h * 0.025f
            for (a in lastAchievementsNew.take(3)) {
                canvas.drawText("🏆 ${a.title}", w / 2, y, textPaint)
                y += h * 0.03f
            }
        }
        drawButton(canvas, btnRestart, "↻  PLAY AGAIN")
        drawButton(canvas, btnMenu, "◄  MENU")
    }

    private fun drawButton(canvas: Canvas, r: RectF, text: String, bg: Int = 0xFF2A2A5E.toInt()) {
        paint.color = bg
        canvas.drawRoundRect(r, 24f, 24f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = 0xFFFFD93D.toInt()
        canvas.drawRoundRect(r, 24f, 24f, paint)
        paint.style = Paint.Style.FILL
        textPaint.color = 0xFFFFFFFF.toInt()
        textPaint.textSize = r.height() * 0.42f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(text, r.centerX(), r.centerY() + r.height() * 0.15f, textPaint)
    }

    private fun drawMuteButton(canvas: Canvas) {
        paint.color = 0xAA000000.toInt()
        canvas.drawCircle(btnMute.centerX(), btnMute.centerY(), btnMute.width() / 2f, paint)
        textPaint.color = if (sound.muted) 0xFFFF5757.toInt() else 0xFFFFFFFF.toInt()
        textPaint.textSize = btnMute.width() * 0.5f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(if (sound.muted) "🔇" else "🔊",
            btnMute.centerX(), btnMute.centerY() + btnMute.width() * 0.18f, textPaint)
    }
}
name: Build APK
on: [push, workflow_dispatch]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'
      - uses: android-actions/setup-android@v3
      - uses: gradle/actions/setup-gradle@v3
        with:
          gradle-version: '8.2'
      - name: Build Debug APK
        run: gradle assembleDebug
      - uses: actions/upload-artifact@v4
        with:
          name: chaos-room-apk
          path: app/build/outputs/apk/debug/app-debug.apk
