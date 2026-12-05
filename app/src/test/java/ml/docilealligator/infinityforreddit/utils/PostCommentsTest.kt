package ml.docilealligator.infinityforreddit.utils

import ml.docilealligator.infinityforreddit.TestInfinity
import ml.docilealligator.infinityforreddit.activities.ViewPostDetailActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = TestInfinity::class)
class PostCommentsTest {

    @Test
    fun `the feed context carries what ties the post screen to its feed`() {
        val context = PostComments.feedContext(7, 42L, true)

        assertEquals(7, context.getInt(ViewPostDetailActivity.EXTRA_POST_LIST_POSITION))
        assertEquals(42L, context.getLong(ViewPostDetailActivity.EXTRA_POST_FRAGMENT_ID))
        assertTrue(context.getBoolean(ViewPostDetailActivity.EXTRA_IS_NSFW_SUBREDDIT))
    }

    @Test
    fun `a post not found in the feed has no position to hand on`() {
        val context = PostComments.feedContext(-1, 42L, false)

        assertFalse(context.containsKey(ViewPostDetailActivity.EXTRA_POST_LIST_POSITION))
        assertEquals(42L, context.getLong(ViewPostDetailActivity.EXTRA_POST_FRAGMENT_ID))
    }
}
