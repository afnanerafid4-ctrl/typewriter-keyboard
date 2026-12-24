package com.example.typewriterkb

import android.graphics.Typeface
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout

class TypewriterImeService : InputMethodService() {

    private var isShifted = false
    private val keyButtons = mutableListOf<Button>()

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.keyboard_typewriter, null)
        keyButtons.clear()

        fun collectButtons(parent: View) {
            if (parent is Button) {
                keyButtons.add(parent)
                parent.typeface = Typeface.SERIF
            } else if (parent is LinearLayout) {
                for (i in 0 until parent.childCount) {
                    collectButtons(parent.getChildAt(i))
                }
            }
        }
        collectButtons(view)

        val letters = setOf(
            "q","w","e","r","t","y","u","i","o","p",
            "a","s","d","f","g","h","j","k","l",
            "z","x","c","v","b","n","m"
        )

        keyButtons.forEach { btn ->
            val label = btn.text?.toString()?.lowercase() ?: return@forEach
            when {
                label in letters -> {
                    btn.setOnClickListener {
                        animateKey(btn)
                        val ch = if (isShifted) label.uppercase() else label
                        currentInputConnection?.commitText(ch, 1)
                        if (isShifted) {
                            isShifted = false
                            updateShiftState(letters)
                        }
                    }
                }
                label == "shift" -> {
                    btn.setOnClickListener {
                        animateKey(btn)
                        isShifted = !isShifted
                        updateShiftState(letters)
                    }
                }
                label == "del" || label == "bksp" -> {
                    btn.setOnClickListener {
                        animateKey(btn)
                        currentInputConnection?.deleteSurroundingText(1, 0)
                    }
                }
                label == "space" -> {
                    btn.setOnClickListener {
                        animateKey(btn)
                        currentInputConnection?.commitText(" ", 1)
                    }
                }
                label == "enter" -> {
                    btn.setOnClickListener {
                        animateKey(btn)
                        val ic = currentInputConnection ?: return@setOnClickListener
                        val info = currentInputEditorInfo
                        val action = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: 0
                        if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
                            ic.performEditorAction(action)
                        } else {
                            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
                        }
                    }
                }
            }
        }

        updateShiftState(letters)
        return view
    }

    private fun animateKey(view: View) {
        val press = AnimationUtils.loadAnimation(this, R.anim.key_press)
        val release = AnimationUtils.loadAnimation(this, R.anim.key_release)
        press.setAnimationListener(object : Animation.AnimationListener {
            override fun onAnimationStart(animation: Animation?) {}
            override fun onAnimationEnd(animation: Animation?) {
                view.startAnimation(release)
            }
            override fun onAnimationRepeat(animation: Animation?) {}
        })
        view.startAnimation(press)
    }

    private fun updateShiftState(letters: Set<String>) {
        keyButtons.forEach { btn ->
            val current = btn.text?.toString() ?: return@forEach
            val lower = current.lowercase()
            if (lower in letters) {
                btn.text = if (isShifted) lower.uppercase() else lower
            }
        }
    }
}
