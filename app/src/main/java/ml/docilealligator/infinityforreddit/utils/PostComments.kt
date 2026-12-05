package ml.docilealligator.infinityforreddit.utils

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.ViewPostDetailActivity
import ml.docilealligator.infinityforreddit.events.ScrollToCommentsEvent
import ml.docilealligator.infinityforreddit.post.Post
import org.greenrobot.eventbus.EventBus

/** Leaves a media viewer for the comments of the post the media belongs to. */
object PostComments {
    /** Set on a viewer opened from the post's own screen, which is then still underneath it. */
    const val EXTRA_OPENED_FROM_POST = "EOFP"

    /**
     * Set on a viewer opened from a feed, where the post's own screen is not underneath: what that
     * screen needs to be the same one a tap on the post opens, with the posts either side of it in
     * the feed to swipe to. See [feedContext].
     */
    const val EXTRA_FEED_CONTEXT = "EFC"

    /** The extras of the post screen that tie it to the feed it was opened from. */
    @JvmStatic
    fun feedContext(position: Int, postFragmentId: Long, isNsfwSubreddit: Boolean): Bundle = Bundle().apply {
        if (position >= 0) {
            putInt(ViewPostDetailActivity.EXTRA_POST_LIST_POSITION, position)
        }
        putLong(ViewPostDetailActivity.EXTRA_POST_FRAGMENT_ID, postFragmentId)
        putBoolean(ViewPostDetailActivity.EXTRA_IS_NSFW_SUBREDDIT, isNsfwSubreddit)
    }

    /**
     * Closes [viewer] with the post's screen showing its first comment: the one underneath if the
     * viewer was opened from it, otherwise a new one. [post] saves that screen fetching the post
     * again, where the viewer has it.
     */
    @JvmStatic
    fun show(viewer: Activity, postId: String, post: Post?) {
        if (viewer.intent.getBooleanExtra(EXTRA_OPENED_FROM_POST, false)) {
            EventBus.getDefault().post(ScrollToCommentsEvent(postId))
        } else {
            val intent = Intent(viewer, ViewPostDetailActivity::class.java)
            if (post != null) {
                intent.putExtra(ViewPostDetailActivity.EXTRA_POST_DATA, post)
            } else {
                intent.putExtra(ViewPostDetailActivity.EXTRA_POST_ID, postId)
            }
            intent.putExtra(ViewPostDetailActivity.EXTRA_SCROLL_TO_COMMENTS, true)
            viewer.intent.getBundleExtra(EXTRA_FEED_CONTEXT)?.let { intent.putExtras(it) }
            viewer.startActivity(intent)
        }
        viewer.finish()
        viewer.overridePendingTransition(0, R.anim.slide_out_up)
    }
}
