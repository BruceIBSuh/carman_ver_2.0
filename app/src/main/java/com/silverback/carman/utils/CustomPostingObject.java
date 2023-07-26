package com.silverback.carman.utils;

import android.os.Parcel;
import android.os.Parcelable;
import androidx.annotation.Keep;
import com.google.firebase.firestore.PropertyName;
import java.util.Date;
import java.util.List;

public class CustomPostingObject implements Parcelable {

    @Keep
    public CustomPostingObject() {}

    @PropertyName("auto_filter")
    public List<String> autofilter;

    @PropertyName("cnt_comment")
    public int cntComment;

    @PropertyName("cnt_compathy")
    public int cntCompathy;

    @PropertyName("cnt_view")
    public int cntView;

    @PropertyName("isAutoclub")
    public boolean isAutoclub;

    @PropertyName("isGeneral")
    public boolean isGeneral;

    @PropertyName("post_content")
    public String postContent;

    @PropertyName("post_images")
    public List<String> postImages;

    @PropertyName("post_title")
    public String postTitle;

    @PropertyName("timestamp")
    public Date timestamp;

    @PropertyName("user_id")
    public String userId;

    @PropertyName("user_name")
    public String userName;

    @PropertyName("user_pic")
    public String userPic;

    @PropertyName("post_images")
    public List<String> getPostImages() { return postImages; }

    @PropertyName("auto_filter")
    public List<String> getAutofilter() { return autofilter; }

    protected CustomPostingObject(Parcel in) {
        autofilter = in.createStringArrayList();
        cntComment = in.readInt();
        cntCompathy = in.readInt();
        cntView = in.readInt();
        isAutoclub = in.readByte() != 0;
        isGeneral = in.readByte() != 0;
        postContent = in.readString();
        postImages = in.createStringArrayList();
        postTitle = in.readString();
        timestamp = new Date(in.readLong());
        userId = in.readString();
        userName = in.readString();
        userPic = in.readString();
    }

    public static final Creator<CustomPostingObject> CREATOR = new Creator<CustomPostingObject>() {
        @Override
        public CustomPostingObject createFromParcel(Parcel in) {
            return new CustomPostingObject(in);
        }

        @Override
        public CustomPostingObject[] newArray(int size) {
            return new CustomPostingObject[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeStringList(autofilter);
        parcel.writeInt(cntComment);
        parcel.writeInt(cntCompathy);
        parcel.writeInt(cntView);
        parcel.writeByte((byte) (isAutoclub ? 1 : 0));
        parcel.writeByte((byte) (isGeneral ? 1 : 0));
        parcel.writeString(postContent);
        parcel.writeStringList(postImages);
        parcel.writeString(postTitle);
        parcel.writeLong(timestamp.getTime());
        parcel.writeString(userId);
        parcel.writeString(userName);
        parcel.writeString(userPic);
    }
}
