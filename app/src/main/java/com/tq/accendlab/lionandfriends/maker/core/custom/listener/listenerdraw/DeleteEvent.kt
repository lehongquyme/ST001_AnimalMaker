package com.tq.accendlab.lionandfriends.maker.core.custom.listener.listenerdraw

import android.view.MotionEvent
import com.tq.accendlab.lionandfriends.maker.core.custom.DrawView

class DeleteEvent : DrawEvent {
    override fun onActionDown(tattooView: DrawView?, event: MotionEvent?) {}
    override fun onActionMove(tattooView: DrawView?, event: MotionEvent?) {}
    override fun onActionUp(tattooView: DrawView?, event: MotionEvent?) {
        if (!tattooView!!.isLocking()) {
            tattooView.removeDrawCurrent()
        }
    }
}
