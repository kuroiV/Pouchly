package com.pouchly.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pouchly.app.data.local.db.ConversationEntity
import com.pouchly.app.data.local.db.MessageEntity
import com.pouchly.app.data.local.db.PouchlyDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PouchlyDatabaseTest {
    private lateinit var db: PouchlyDatabase

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PouchlyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun insertConversationAndMessages_cascadesOnDelete() = runBlocking {
        db.conversationDao().upsert(
            ConversationEntity("c1", "Test Chat", "Gemini Flash", 100L, 100L, 1)
        )
        db.messageDao().upsert(
            MessageEntity("m1", "c1", "USER", "Halo", 101L, null, null, null, null, false, "[]", "[]", false)
        )
        assertEquals(1, db.messageDao().countForConversation("c1"))
        db.conversationDao().deleteById("c1")
        assertEquals(0, db.conversationDao().observeAll().first().size)
        assertEquals(0, db.messageDao().countForConversation("c1"))
    }
}
