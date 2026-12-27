package co.slashtype.android

import android.app.Activity
import com.google.android.play.core.review.ReviewManagerFactory

/** Google Play's own small card that asks for a rating. */
object Rating {
    fun ask(activity: Activity) {
        val desk = ReviewManagerFactory.create(activity)
        desk.requestReviewFlow().addOnSuccessListener { desk.launchReviewFlow(activity, it) }
    }
}
