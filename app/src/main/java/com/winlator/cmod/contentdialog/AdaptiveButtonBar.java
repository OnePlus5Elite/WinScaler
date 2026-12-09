package com.winlator.cmod.contentdialog;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;

/**
 * Dialog button row that turns into a column when the buttons do not fit side by side. Children
 * keep their XML order (neutral, negative, positive) for the row; the column is built backwards so
 * the positive action stays first, then the negative, then the neutral one.
 */
public class AdaptiveButtonBar extends ViewGroup {
    private final int gap;
    private boolean vertical;

    public AdaptiveButtonBar(Context context) {
        this(context, null);
    }

    public AdaptiveButtonBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        gap = Math.round(8 * getResources().getDisplayMetrics().density);
    }

    private List<View> visibleChildren() {
        List<View> children = new ArrayList<>(getChildCount());
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child.getVisibility() != GONE) children.add(child);
        }
        return children;
    }

    private void measureNatural(View child, int availableWidth) {
        int widthSpec = MeasureSpec.makeMeasureSpec(Math.max(0, availableWidth), MeasureSpec.AT_MOST);
        int heightSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        child.measure(widthSpec, heightSpec);
    }

    private void measureFullWidth(View child, int width) {
        int widthSpec = MeasureSpec.makeMeasureSpec(Math.max(0, width), MeasureSpec.EXACTLY);
        int heightSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        child.measure(widthSpec, heightSpec);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int available = Math.max(0, widthSize - getPaddingLeft() - getPaddingRight());
        List<View> children = visibleChildren();

        int rowWidth = 0;
        int rowHeight = 0;
        for (View child : children) {
            measureNatural(child, available);
            rowWidth += child.getMeasuredWidth();
            rowHeight = Math.max(rowHeight, child.getMeasuredHeight());
        }
        if (children.size() > 1) rowWidth += gap * (children.size() - 1);

        vertical = children.size() > 1 && rowWidth > available;

        if (vertical) {
            int columnHeight = getPaddingTop() + getPaddingBottom();
            for (View child : children) {
                measureFullWidth(child, available);
                columnHeight += child.getMeasuredHeight();
            }
            if (children.size() > 1) columnHeight += gap * (children.size() - 1);
            setMeasuredDimension(
                    resolveSize(widthSize, widthMeasureSpec),
                    resolveSize(columnHeight, heightMeasureSpec)
            );
        } else {
            setMeasuredDimension(
                    resolveSize(widthSize, widthMeasureSpec),
                    resolveSize(rowHeight + getPaddingTop() + getPaddingBottom(), heightMeasureSpec)
            );
        }
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        List<View> children = visibleChildren();
        if (children.isEmpty()) return;

        int contentTop = getPaddingTop();
        int contentBottom = bottom - top - getPaddingBottom();
        int contentHeight = Math.max(0, contentBottom - contentTop);

        if (vertical) {
            int y = contentTop;
            for (int i = children.size() - 1; i >= 0; i--) {
                View child = children.get(i);
                int childHeight = child.getMeasuredHeight();
                child.layout(getPaddingLeft(), y, getPaddingLeft() + child.getMeasuredWidth(), y + childHeight);
                y += childHeight + gap;
            }
        } else {
            int totalWidth = 0;
            for (View child : children) totalWidth += child.getMeasuredWidth();
            if (children.size() > 1) totalWidth += gap * (children.size() - 1);

            int x = right - left - getPaddingRight() - totalWidth;
            for (View child : children) {
                int childWidth = child.getMeasuredWidth();
                int childHeight = child.getMeasuredHeight();
                int childTop = contentTop + Math.max(0, (contentHeight - childHeight) / 2);
                child.layout(x, childTop, x + childWidth, childTop + childHeight);
                x += childWidth + gap;
            }
        }
    }

    @Override
    protected LayoutParams generateDefaultLayoutParams() {
        return new MarginLayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
    }

    @Override
    protected LayoutParams generateLayoutParams(LayoutParams params) {
        return params instanceof MarginLayoutParams
                ? new MarginLayoutParams((MarginLayoutParams) params)
                : new MarginLayoutParams(params);
    }

    @Override
    public LayoutParams generateLayoutParams(AttributeSet attrs) {
        return new MarginLayoutParams(getContext(), attrs);
    }

    @Override
    protected boolean checkLayoutParams(LayoutParams params) {
        return params instanceof MarginLayoutParams;
    }
}
