package com.silverback.carman.utils;

import com.google.firebase.firestore.DocumentSnapshot;

public class MultiTypePostingItem {
    private DocumentSnapshot snapshot;
    private int viewType;
    private int itemIndex;
    private int itemId;

    public MultiTypePostingItem(DocumentSnapshot snapshot) {
        this.snapshot = snapshot;
    }

    public MultiTypePostingItem(DocumentSnapshot snapshot, int viewType, int index) {
        this.snapshot = snapshot;
        this.viewType = viewType;
        this.itemIndex = index;
        this.itemId = hashCode();
    }

    public MultiTypePostingItem(int viewType){
        this.viewType = viewType;
    }

    public DocumentSnapshot getDocument() {
        return snapshot;
    }
    public int getViewType() {
        return viewType;
    }
    public int getViewId() {
        return this.hashCode();
    }
    public int getId() { return this.itemId; }
    public int getItemIndex() { return this.itemIndex; }
}
