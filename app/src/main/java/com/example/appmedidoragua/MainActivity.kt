package com.example.appmedidoragua

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import com.example.appmedidoragua.historial.HistorialFragment
import com.example.appmedidoragua.registro.RegistroFragment
import com.google.android.material.tabs.TabLayout

class MainActivity : AppCompatActivity() {
    private var selectedTab = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        // Historial queda a la izquierda; el formulario se abre al iniciar.
        selectedTab = savedInstanceState?.getInt("selected_tab", 1) ?: 1
        val tabs = findViewById<TabLayout>(R.id.tabs)
        tabs.addTab(tabs.newTab().setText(R.string.tab_historial), false)
        tabs.addTab(tabs.newTab().setText(R.string.tab_registro), false)
        tabs.selectTab(tabs.getTabAt(selectedTab))
        mostrarTab(selectedTab)
        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                selectedTab = tab.position
                mostrarTab(selectedTab)
            }
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
    }

    private fun mostrarTab(position: Int) {
        val manager = supportFragmentManager
        val tag = if (position == 0) "historial" else "registro"
        val selected = manager.findFragmentByTag(tag) ?: crearTab(position)
        manager.beginTransaction().apply {
            manager.fragments.forEach { fragment ->
                if (fragment !== selected) {
                    hide(fragment)
                    setMaxLifecycle(fragment, Lifecycle.State.STARTED)
                }
            }
            if (!selected.isAdded) add(R.id.tab_content, selected, tag)
            show(selected)
            setMaxLifecycle(selected, Lifecycle.State.RESUMED)
        }.commitNow()
    }

    private fun crearTab(position: Int): Fragment =
        if (position == 0) HistorialFragment() else RegistroFragment()

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("selected_tab", selectedTab)
        super.onSaveInstanceState(outState)
    }
}
