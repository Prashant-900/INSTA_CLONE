package com.prashant.insta_copy;

public class chatmodel {
    String message,senderid,timespam;
    public chatmodel() {}
    public chatmodel(String message, String senderid, String timespam) {
        this.message = message;
        this.senderid = senderid;
        this.timespam = timespam;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getSenderid() {
        return senderid;
    }

    public void setSenderid(String senderid) {
        this.senderid = senderid;
    }

    public String getTimespam() {
        return timespam;
    }

    public void setTimespam(String timespam) {
        this.timespam = timespam;
    }
}
