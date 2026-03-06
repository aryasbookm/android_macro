package com.aryasaputra.macrostarter

import android.os.Bundle
import android.view.Menu
import android.widget.FrameLayout
import com.google.android.material.bottomnavigation.BottomNavigationView
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment

class MainActivity : AppCompatActivity() {

    private lateinit var container: FrameLayout
    private lateinit var bottomNav: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        container = findViewById(R.id.fragmentContainer)
        bottomNav = findViewById(R.id.bottomNavigation)

        setupBottomMenu(bottomNav.menu)
        bottomNav.setOnItemSelectedListener {
            when (it.itemId) {
                MENU_HOME -> showFragment(HomeFragment())
                MENU_TUTORIAL -> showFragment(TutorialFragment())
                MENU_PROFILE -> showFragment(ProfileFragment())
                else -> false
            }
        }

        if (savedInstanceState == null) {
            bottomNav.selectedItemId = MENU_HOME
        }
    }

    private fun showFragment(fragment: Fragment): Boolean {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
        return true
    }

    private fun setupBottomMenu(menu: Menu) {
        menu.add(Menu.NONE, MENU_HOME, Menu.NONE, getString(R.string.menu_home))
            .setIcon(android.R.drawable.ic_menu_view)
        menu.add(Menu.NONE, MENU_TUTORIAL, Menu.NONE, getString(R.string.menu_tutorial))
            .setIcon(android.R.drawable.ic_menu_info_details)
        menu.add(Menu.NONE, MENU_PROFILE, Menu.NONE, getString(R.string.menu_profile))
            .setIcon(android.R.drawable.ic_menu_manage)
    }

    companion object {
        private const val MENU_HOME = 11
        private const val MENU_TUTORIAL = 12
        private const val MENU_PROFILE = 13
    }
}
