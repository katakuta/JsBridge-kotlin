package com.example.myapplication

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.myapplication.databinding.ActivityHomeBinding

class HomeActivity : ComponentActivity() {

    private lateinit var binding: ActivityHomeBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupLists()
        setupTabBar()
    }

    private fun setupLists() {
        // List 1: Native Pages
        val nativeItems =
                listOf(
                        CardItem("Native Test", "Go to /test/page1"),
                        CardItem("Bridge Test", "JsBridge Demo"),
                )
        val adapter1 =
                CardAdapter(nativeItems) { item ->
                    when (item.title) {
                        "Bridge Test" -> startActivity(Intent(this, BridgeTestActivity::class.java))
                        else -> startActivity(Intent(this, NativeTestActivity::class.java))
                    }
                }
        binding.rvList1.adapter = adapter1
        // layoutManager 已经在 XML 中设置了，但为了保险起见，可以在代码中再确认，或者不做。
        // XML 中 app:layoutManager="androidx.recyclerview.widget.LinearLayoutManager" 应该足够。
        // 不过 ViewBinding 有时需要明确 Context。如果 XML 设置了就不用管。

        // List 2: Web Views
        val webItems =
                listOf(
                        CardItem("Web View 1", "Go to /web/view"),
                )
        val adapter2 =
                CardAdapter(webItems) { item ->
                    // 打开 WebView 页面
                    startActivity(Intent(this, WebActivity::class.java))
                }
        binding.rvList2.adapter = adapter2
    }

    private fun setupTabBar() {
        binding.tabHome.setOnClickListener { showTabAlert("Home") }

        binding.tabProfile.setOnClickListener { showTabAlert("Profile") }
    }

    private fun showTabAlert(tabName: String) {
        AlertDialog.Builder(this)
                .setTitle("Tab Clicked")
                .setMessage("您点击了[$tabName]")
                .setPositiveButton("OK", null)
                .show()
    }
}
