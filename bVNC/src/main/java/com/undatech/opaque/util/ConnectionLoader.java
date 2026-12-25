package com.undatech.opaque.util;

import android.content.Context;
import android.util.Log;

import com.iiordanov.bVNC.ConnectionBean;
import com.iiordanov.bVNC.Database;
import com.undatech.opaque.Connection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class ConnectionLoader {
    private static final String TAG = "ConnectionLoader";
    private final Context appContext;
    private final Map<String, Connection> connectionsById;
    private int numConnections = 0;

    public ConnectionLoader(Context appContext) {
        this.appContext = appContext;
        this.connectionsById = new HashMap<>();
        loadConnectionsById();
    }

    public Map<String, Connection> loadConnectionsById() {
        loadFromDatabase();
        return connectionsById;
    }

    private void loadFromDatabase() {
        Database.runWritable(this.appContext, db -> {
            ArrayList<ConnectionBean> connections = new ArrayList<>();
            ConnectionBean.getAll(db, ConnectionBean.GEN_TABLE_NAME, connections, ConnectionBean.newInstance(appContext));
            Iterator<ConnectionBean> it = connections.iterator();
            while (it.hasNext()) {
                if (it.next().getInvisible()) {
                    it.remove();
                }
            }
            Collections.sort(connections);
            numConnections = connections.size();
            if (connections.isEmpty()) {
                Log.i(TAG, "No connections in the database");
            } else {
                for (int i = 0; i < connections.size(); i++) {
                    Connection connection = connections.get(i);
                    connection.setRuntimeId(Integer.toString(i));
                    connectionsById.put(Integer.toString(i), connection);
                }
            }
        });
    }

    public Map<String, Connection> getConnectionsById() {
        return connectionsById;
    }
}
