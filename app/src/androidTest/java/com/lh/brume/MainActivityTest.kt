package com.lh.brume

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Tests exécutés sur l'émulateur Android 10 (API 29) dans la CI. */
@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    @get:Rule
    val activityRule = ActivityScenarioRule(MainActivity::class.java)

    @Test
    fun barreDAdresseEtBoutonsVisibles() {
        onView(withId(R.id.urlBar)).check(matches(isDisplayed()))
        onView(withId(R.id.btnTabs)).check(matches(isDisplayed()))
        onView(withId(R.id.btnMenu)).check(matches(isDisplayed()))
    }

    @Test
    fun unSeulOngletAuDemarrage() {
        // Le compteur d'onglets affiche 1 au lancement (on évite d'ouvrir un dialogue, qui masquerait l'écran)
        onView(withId(R.id.btnTabs)).check(matches(withText("1")))
    }
}
