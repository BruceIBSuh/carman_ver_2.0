package com.silverback.carman.utils;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.silverback.carman.BoardActivity;

public class QueryPostPaginationUtil {

    private final OnQueryPaginationCallback mCallback;
    private final FirebaseFirestore firestore;
    private CollectionReference colRef;
    private Query query;
    private QuerySnapshot querySnapshot;
    private boolean isViewOrder;
    private String field;
    private final int PAGINATION;
    private final int PAGING_COMMENT;

    public interface OnQueryPaginationCallback {
        void getFirstQueryResult(QuerySnapshot postShots);
        void getNextQueryResult(QuerySnapshot nextShots);
        void getLastQueryResult(QuerySnapshot lastShots);
        void getQueryErrorResult(Exception e);
    }

    public QueryPostPaginationUtil(FirebaseFirestore firestore,
                                   FirebaseRemoteConfig config,
                                   OnQueryPaginationCallback callback) {
        this.firestore = firestore;
        mCallback = callback;

        PAGINATION = (int)config.getLong("paging_post");
        PAGING_COMMENT = (int)config.getLong("paging_comment");
    }

    public void setAutoClubOrder(boolean b) {
        this.isViewOrder = b;
    }

    public void setPostQuery(CollectionReference colRef, int category) {
        this.querySnapshot = null;
        this.colRef = colRef;

        switch(BoardActivity.PostingBoard.values()[category]){
            case RECENT:
                this.field = "timestamp";
                query = colRef.whereEqualTo("isGeneral", true).orderBy(field, Query.Direction.DESCENDING);
                break;
            case POPULAR:
                this.field = "cnt_view";
                query = colRef.whereEqualTo("isGeneral", true).orderBy(field, Query.Direction.DESCENDING);
                break;
            case AUTOCLUB:
                this.field = (isViewOrder)? "cnt_view" : "timestamp";
                query = colRef.whereEqualTo("isAutoClub", true).orderBy(field, Query.Direction.DESCENDING);
                break;
            case NOTI:
                this.field = "timestamp";
                query = firestore.collection("admin_post")
                        .orderBy("isHeader", Query.Direction.DESCENDING)
                        .orderBy("timestamp", Query.Direction.DESCENDING);
                break;
        }

        query.limit(PAGINATION).get().addOnSuccessListener(querySnapshot -> {
            this.querySnapshot = querySnapshot;
            mCallback.getFirstQueryResult(querySnapshot);
        }).addOnFailureListener(mCallback::getQueryErrorResult);
    }

    public void setAutofilterQuery(String field) {
        this.querySnapshot = null;
        this.field = field;
        colRef.whereEqualTo("isAutoClub", true).orderBy(field, Query.Direction.DESCENDING)
                .limit(PAGINATION).get()
                .addOnSuccessListener(querySnapshot -> {
                    this.querySnapshot = querySnapshot;
                    mCallback.getFirstQueryResult(querySnapshot);
                }).addOnFailureListener(mCallback::getQueryErrorResult);
    }

    public void setNextPostQuery() {
        DocumentSnapshot lastVisible = querySnapshot.getDocuments().get(querySnapshot.size() - 1);
        query.startAfter(lastVisible).limit(PAGINATION).get().addOnSuccessListener(nextshots -> {
            this.querySnapshot = nextshots;
            if(nextshots.size() >= PAGINATION) mCallback.getNextQueryResult(nextshots);
            else mCallback.getLastQueryResult(nextshots);

        }).addOnFailureListener(mCallback::getQueryErrorResult);
    }

    public void setCommentQuery(DocumentReference docRef, String field){
        querySnapshot = null;
        this.field = field;
        query = docRef.collection("comments").orderBy(field, Query.Direction.DESCENDING).limit(PAGING_COMMENT);
        query.get().addOnSuccessListener(queryCommentShot -> {
            this.querySnapshot = queryCommentShot;
            mCallback.getFirstQueryResult(queryCommentShot);
        }).addOnFailureListener(mCallback::getQueryErrorResult);
    }

    public void setNextCommentQuery() {
        DocumentSnapshot lastVisible = querySnapshot.getDocuments().get(querySnapshot.size() - 1);
        query.startAfter(lastVisible).limit(PAGING_COMMENT).get().addOnSuccessListener(comments ->{
            this.querySnapshot = comments;
            if(comments.size() >= PAGING_COMMENT) mCallback.getNextQueryResult(querySnapshot);
            else mCallback.getLastQueryResult(querySnapshot);

        }).addOnFailureListener(mCallback::getQueryErrorResult);
    }
}
