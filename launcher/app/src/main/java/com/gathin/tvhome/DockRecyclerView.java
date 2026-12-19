package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.util.AttributeSet;
import androidx.recyclerview.widget.RecyclerView;

/** Keep adjacent pages inside a narrowed dock, while allowing vertical focus zoom and its glass band. */
public final class DockRecyclerView extends RecyclerView {
    private boolean dockViewport;
    private final Rect viewportClip=new Rect();
    private final int baseLeft,baseRight;
    public DockRecyclerView(Context context,AttributeSet attributes){super(context,attributes);baseLeft=getPaddingLeft();baseRight=getPaddingRight();}
    int baseInnerWidth(){return Math.max(0,(getWidth()>0?getWidth():getMeasuredWidth())-baseLeft-baseRight);}
    void styleInset(int extra){int left=baseLeft+Math.max(0,extra),right=baseRight+Math.max(0,extra);if(getPaddingLeft()!=left||getPaddingRight()!=right){setPadding(left,getPaddingTop(),right,getPaddingBottom());post(this::requestLayout);}}
    int clipTileContent(Canvas canvas){int save=canvas.save();if(dockViewport){canvas.getClipBounds(viewportClip);canvas.clipRect(getPaddingLeft(),viewportClip.top,getWidth()-getPaddingRight(),viewportClip.bottom);}return save;}
    void clipDockViewport(boolean enabled){if(dockViewport!=enabled){dockViewport=enabled;invalidate();}}
    @Override public void draw(Canvas canvas){int save=canvas.save();if(dockViewport){canvas.getClipBounds(viewportClip);canvas.clipRect(0,viewportClip.top,getWidth(),viewportClip.bottom);}super.draw(canvas);canvas.restoreToCount(save);}
    @Override protected void dispatchDraw(Canvas canvas){
        int save=clipTileContent(canvas);
        super.dispatchDraw(canvas);canvas.restoreToCount(save);
    }
}
