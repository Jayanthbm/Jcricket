package com.jayanth.jcricket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jayanth.jcricket.ui.theme.JcricketTheme
import com.jayanth.jcricket.ui.theme.NightCanvas
import com.jayanth.jcricket.ui.viewmodel.HomeViewModel
import com.jayanth.jcricket.ui.viewmodel.MatchViewModel
import com.jayanth.jcricket.ui.views.HomeScreen
import com.jayanth.jcricket.ui.views.MatchDetailsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JcricketTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = NightCanvas,
                ) { innerPadding ->
                    val homeViewModel: HomeViewModel = viewModel()
                    val matchViewModel: MatchViewModel = viewModel()
                    val selectedMatchId by matchViewModel.selectedMatchId.collectAsState()

                    val matchId = selectedMatchId
                    if (matchId == null) {
                        HomeScreen(
                            viewModel = homeViewModel,
                            onMatchClick = { matchViewModel.openMatch(it) },
                            modifier = Modifier.padding(innerPadding),
                        )
                    } else {
                        MatchDetailsScreen(
                            viewModel = matchViewModel,
                            onBack = { matchViewModel.closeMatchDetails() },
                            modifier = Modifier.padding(innerPadding),
                        )
                    }
                }
            }
        }
    }
}
