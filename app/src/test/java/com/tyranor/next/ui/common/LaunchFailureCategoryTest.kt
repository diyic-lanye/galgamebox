package com.tyranor.next.ui.common

import com.tyranor.next.core.game.launch.LaunchResult
import com.tyranor.next.core.game.save.sync.SaveSyncError
import org.junit.Assert.assertEquals
import org.junit.Test

class LaunchFailureCategoryTest {
    @Test fun failuresAreGroupedByThePartTheUserCanActOn() {
        assertEquals(LaunchFailureCategory.PERMISSION, LaunchResult.Failure.AllFilesAccessMissing.failureCategory())
        assertEquals(LaunchFailureCategory.GAME_FILES, LaunchResult.Failure.GameDirUnresolved.failureCategory())
        assertEquals(
            LaunchFailureCategory.SAVE,
            LaunchResult.Failure.SavePreparationFailed(SaveSyncError.GAME_RUNNING).failureCategory(),
        )
        assertEquals(LaunchFailureCategory.ENGINE, LaunchResult.Failure.CmvsInitFailed("audio").failureCategory())
        assertEquals(LaunchFailureCategory.EXTERNAL, LaunchResult.Failure.DroidDeckNotInstalled.failureCategory())
        assertEquals(LaunchFailureCategory.SETTINGS, LaunchResult.Failure.ArtemisSettingsUnavailable.failureCategory())
        assertEquals(LaunchFailureCategory.ENGINE, LaunchResult.Failure.StartFailed(null).failureCategory())
    }
}
