package org.supertuxkart.home;

import android.app.Service;
import android.content.ComponentName;
import android.content.Intent;
import android.content.res.XmlResourceParser;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;

import java.io.IOException;

/** Supplies the game's public shortcuts. */
public final class HomeContentService extends Service {
    private HandlerThread worker;
    private Messenger messenger;

    @Override public void onCreate() {
        super.onCreate();
        worker = new HandlerThread("home-content");
        worker.start();
        messenger = new Messenger(new Handler(worker.getLooper(), this::handleRequest));
    }

    @Override public IBinder onBind(Intent intent) {
        return intent != null && "com.gentv.tv.home.BIND_CONTENT".equals(intent.getAction())
                ? messenger.getBinder() : null;
    }

    @Override public void onDestroy() {
        worker.quitSafely();
        super.onDestroy();
    }

    private boolean handleRequest(Message request) {
        if (request.what != 1 || request.replyTo == null || request.sendingUid < 0) return true;
        Bundle data = request.getData();
        ComponentName component = ComponentName.unflattenFromString(data.getString("component", ""));
        ComponentName expected = new ComponentName(getPackageName(),
                getPackageName() + ".SuperTuxKartActivity");
        if (data.getInt("protocolMajor", 0) != 1 || !expected.equals(component)) return true;
        try {
            Message reply = Message.obtain(null, 2);
            reply.arg1 = request.arg1;
            Bundle result = new Bundle();
            result.putString("snapshot", snapshot(data.getBoolean("mediaGrid", false)).toString());
            reply.setData(result);
            request.replyTo.send(reply);
        } catch (Exception error) {
            Log.w("HomeContent", "Could not provide shortcuts", error);
        }
        return true;
    }

    private JSONObject snapshot(boolean grid) throws Exception {
        JSONObject root = new JSONObject();
        root.put("protocolMajor", 1);
        root.put("snapshotId", "game-shortcuts-v1");
        root.put("template", grid ? "media_grid" : "media_row");
        root.put("title", "SuperTuxKart");
        root.put("privacy", "public");
        root.put("ttlSeconds", 300);
        JSONArray items = new JSONArray();
        int xmlId = getResources().getIdentifier("home_grid", "xml", getPackageName());
        String activity = new ComponentName(getPackageName(),
                getPackageName() + ".SuperTuxKartActivity").flattenToShortString();
        try (XmlResourceParser parser = getResources().getXml(xmlId)) {
            for (int event = parser.next(); event != XmlPullParser.END_DOCUMENT; event = parser.next()) {
                if (event != XmlPullParser.START_TAG || !"item".equals(parser.getName())) continue;
                if (!grid && items.length() == 6) break;
                JSONObject item = new JSONObject();
                copyText(parser, item, "id");
                copyText(parser, item, "title");
                copyText(parser, item, "subtitle");
                copyText(parser, item, "actionId");
                copyText(parser, item, "group");
                item.put("activity", activity);
                int imageId = parser.getAttributeResourceValue(null, "image", 0);
                if (imageId != 0) item.put("image", "android.resource://" + getPackageName() + "/" + imageId);
                if (parser.getAttributeBooleanValue(null, "showCaption", false)) item.put("showCaption", true);
                if (parser.getAttributeBooleanValue(null, "imageAsBackground", false)) item.put("imageAsBackground", true);
                items.put(item);
            }
        }
        root.put("items", items);
        return root;
    }

    private static void copyText(XmlResourceParser parser, JSONObject target, String name)
            throws JSONException {
        String value = parser.getAttributeValue(null, name);
        if (value != null && !value.isEmpty()) target.put(name, value);
    }
}
