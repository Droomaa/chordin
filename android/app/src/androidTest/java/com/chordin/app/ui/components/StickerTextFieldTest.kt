package com.chordin.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasImeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.text.input.ImeAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.chordin.app.ui.theme.ChordInTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StickerTextFieldTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun imeNextMovesFocusToFollowingField() {
        compose.setContent {
            ChordInTheme(darkTheme = false) {
                var first by remember { mutableStateOf("satu") }
                var second by remember { mutableStateOf("dua") }
                Column {
                    StickerTextField(label = "Pertama", value = first, onValueChange = { first = it }, placeholder = "", imeAction = ImeAction.Next)
                    StickerTextField(label = "Kedua", value = second, onValueChange = { second = it }, placeholder = "", imeAction = ImeAction.Done)
                }
            }
        }

        compose.onNodeWithText("satu").performClick()
        compose.onNodeWithText("satu").performImeAction()

        compose.onNodeWithText("dua").assertIsFocused()
    }

    @Test
    fun imeNextFromPasswordSkipsVisibilityToggle() {
        compose.setContent {
            ChordInTheme(darkTheme = false) {
                Column {
                    StickerTextField(label = "Password", value = "rahasia1", onValueChange = {}, placeholder = "", isPassword = true, imeAction = ImeAction.Next)
                    StickerTextField(label = "Konfirmasi", value = "ulang", onValueChange = {}, placeholder = "", imeAction = ImeAction.Done)
                }
            }
        }

        compose.onNode(hasSetTextAction() and hasImeAction(ImeAction.Next)).performClick().performImeAction()

        compose.onNodeWithText("ulang").assertIsFocused()
    }

    @Test
    fun imeDoneRunsCallback() {
        var done by mutableIntStateOf(0)
        compose.setContent {
            ChordInTheme(darkTheme = false) {
                StickerTextField(label = "Password", value = "rahasia1", onValueChange = {}, placeholder = "", imeAction = ImeAction.Done, onImeAction = { done++ })
            }
        }

        compose.onNodeWithText("rahasia1").performImeAction()

        assertEquals(1, done)
    }
}
