package com.example.liushimin2024110523.exp04

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.tabs.TabLayout

class MainActivity : AppCompatActivity() {
    private lateinit var tabs: TabLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fragment_host)
        configureSystemBars(findViewById(R.id.fragment_host))
        tabs = findViewById(R.id.page_tabs)
        listOf(R.string.tab_profile, R.string.tab_two_cards, R.string.tab_three_cards).forEach {
            tabs.addTab(tabs.newTab().setText(it), false)
        }
        selectPage(savedInstanceState?.getInt("page") ?: 0)
        if (supportFragmentManager.findFragmentById(R.id.page_content) == null) {
            showPage(tabs.selectedTabPosition)
        }
        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) = showPage(tab.position)
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
    }

    fun selectPage(position: Int) {
        tabs.getTabAt(position)?.select()
    }

    private fun showPage(position: Int) {
        val page = when (position) {
            0 -> ProfileFragment()
            1 -> TwoCardGameFragment()
            else -> ThreeCardGameFragment()
        }
        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(R.id.page_content, page)
            .commitNow()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("page", tabs.selectedTabPosition)
        super.onSaveInstanceState(outState)
    }
}
