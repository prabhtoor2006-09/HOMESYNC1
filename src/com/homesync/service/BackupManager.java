// package com.homesync.service;

// import com.homesync.data.Database;
// import java.sql.*;
// import java.time.LocalDateTime;
// import java.time.format.DateTimeFormatter;
// import java.util.*;

// public class BackupManager {
//     private static final int MAX_BACKUPS=10;
//     private final Deque<String> backupStack=new ArrayDeque<>();
//     private final Object autoLock=new Object();
//     private Thread autoBackupThread;

//     public BackupManager(){Database.initialize();rebuildStack();}
//     public synchronized String createBackup(){
//         String name="backup_"+LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS"));
//         String[] tables={"devices","sensors","energy_records","rooms","room_devices","activity_logs"};
//         String[] targets={"backup_devices","backup_sensors","backup_energy","backup_rooms","backup_room_devices","backup_logs"};
//         String[] cols={"device_id,device_type,device_name,is_on","sensor_id,sensor_type,sensor_name,room_name,reading,active","device_id,device_name,power_watts,hours_used,energy_kwh,recorded_at","room_name","room_name,device_id","event_type,details,created_at"};
//         try(Connection c=Database.getConnection()){
//             c.setAutoCommit(false);
//             long id;
//             try(PreparedStatement p=c.prepareStatement("INSERT INTO backup_snapshots(backup_name,created_at) VALUES(?,?)",Statement.RETURN_GENERATED_KEYS)){
//                 p.setString(1,name);p.setTimestamp(2,Timestamp.valueOf(LocalDateTime.now()));p.executeUpdate();
//                 try(ResultSet r=p.getGeneratedKeys()){r.next();id=r.getLong(1);}
//             }
//             for(int i=0;i<tables.length;i++){
//                 String sql="INSERT INTO "+targets[i]+"(backup_id,"+cols[i]+") SELECT "+id+","+cols[i]+" FROM "+tables[i];
//                 try(Statement s=c.createStatement()){s.executeUpdate(sql);}
//             }
//             c.commit();backupStack.push(name);enforceLimit();ActivityLog.getInstance().logBackupCreated(name);return name;
//         }catch(SQLException e){System.err.println("Database backup failed: "+e.getMessage());return null;}
//     }
//     public synchronized boolean restoreBackup(String name){
//         String[] targets={"backup_devices","backup_sensors","backup_energy","backup_rooms","backup_room_devices","backup_logs"};
//         String[] live={"devices","sensors","energy_records","rooms","room_devices","activity_logs"};
//         String[] cols={"device_id,device_type,device_name,is_on","sensor_id,sensor_type,sensor_name,room_name,reading,active","device_id,device_name,power_watts,hours_used,energy_kwh,recorded_at","room_name","room_name,device_id","event_type,details,created_at"};
//         try(Connection c=Database.getConnection()){
//             long id;try(PreparedStatement p=c.prepareStatement("SELECT backup_id FROM backup_snapshots WHERE backup_name=?")){p.setString(1,name);try(ResultSet r=p.executeQuery()){if(!r.next())return false;id=r.getLong(1);}}
//             c.setAutoCommit(false);
//             try(Statement s=c.createStatement()){s.executeUpdate("DELETE FROM room_devices");s.executeUpdate("DELETE FROM rooms");s.executeUpdate("DELETE FROM devices");s.executeUpdate("DELETE FROM sensors");s.executeUpdate("DELETE FROM energy_records");s.executeUpdate("DELETE FROM activity_logs");}
//             for(int i=0;i<targets.length;i++){String q="INSERT INTO "+live[i]+"("+cols[i]+") SELECT "+cols[i]+" FROM "+targets[i]+" WHERE backup_id="+id;try(Statement s=c.createStatement()){s.executeUpdate(q);}}
//             c.commit();ActivityLog.getInstance().logDataRestored(name);return true;
//         }catch(SQLException e){System.err.println("Database restore failed: "+e.getMessage());return false;}
//     }
//     public synchronized boolean restoreLatestBackup(){String n=backupStack.peek();if(n==null){System.out.println("No backups available.");return false;}return restoreBackup(n);}
//     public boolean verifyBackup(String name){try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("SELECT 1 FROM backup_snapshots WHERE backup_name=?")){p.setString(1,name);try(ResultSet r=p.executeQuery()){return r.next();}}catch(SQLException e){return false;}}
//     public synchronized List<String> listBackups(){List<String>a=new ArrayList<>(backupStack);Collections.reverse(a);return a;}
//     public synchronized String getLatestBackupName(){return backupStack.peek();}
//     public void displayBackups(){List<String>a=listBackups();System.out.println("\n===== DATABASE BACKUPS =====");if(a.isEmpty())System.out.println("No backups found.");else for(String n:a)System.out.println(n);}
//     public synchronized boolean deleteBackup(String name){try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("SELECT backup_id FROM backup_snapshots WHERE backup_name=?")){p.setString(1,name);try(ResultSet r=p.executeQuery()){if(!r.next())return false;long id=r.getLong(1);String[] t={"backup_devices","backup_sensors","backup_energy","backup_rooms","backup_room_devices","backup_logs"};for(String x:t)try(PreparedStatement d=c.prepareStatement("DELETE FROM "+x+" WHERE backup_id=?")){d.setLong(1,id);d.executeUpdate();}}try(PreparedStatement d=c.prepareStatement("DELETE FROM backup_snapshots WHERE backup_name=?")){d.setString(1,name);d.executeUpdate();}backupStack.remove(name);return true;}catch(SQLException e){System.err.println(e.getMessage());return false;}}
//     private void rebuildStack(){try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT backup_name FROM backup_snapshots ORDER BY backup_id")){while(r.next())backupStack.push(r.getString(1));}catch(SQLException e){System.err.println(e.getMessage());}}
//     private void enforceLimit(){while(backupStack.size()>MAX_BACKUPS)deleteBackup(backupStack.removeLast());}
//     public boolean startAutoBackup(long interval){if(interval<=0)throw new IllegalArgumentException("Interval must be positive.");synchronized(autoLock){if(autoBackupThread!=null&&autoBackupThread.isAlive())return false;autoBackupThread=new Thread(()->{while(!Thread.currentThread().isInterrupted()){try{Thread.sleep(interval);}catch(InterruptedException e){Thread.currentThread().interrupt();break;}createBackup();}},"AutoBackup");autoBackupThread.setDaemon(true);autoBackupThread.start();return true;}}
//     public boolean stopAutoBackup(){Thread t;synchronized(autoLock){t=autoBackupThread;autoBackupThread=null;}if(t==null)return false;t.interrupt();try{t.join(3000);}catch(InterruptedException e){Thread.currentThread().interrupt();}return true;}
//     public boolean isAutoBackupRunning(){synchronized(autoLock){return autoBackupThread!=null&&autoBackupThread.isAlive();}}
// }

package com.homesync.service;

import com.homesync.data.Database;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class BackupManager {
    private static final int MAX_BACKUPS = 10;
    private final Deque<String> backupStack = new ArrayDeque<>();
    private final Object autoLock = new Object();
    private Thread autoBackupThread;

    public BackupManager() {
        Database.initialize();
        rebuildStack();
    }

    public synchronized String createBackup() {
        String name = "backup_" + LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS"));

        String[] tables = {
            "devices", "sensors", "energy_records",
            "rooms", "room_devices", "activity_logs"
        };

        String[] targets = {
            "backup_devices", "backup_sensors", "backup_energy",
            "backup_rooms", "backup_room_devices", "backup_logs"
        };

        String[] cols = {
            "device_id,device_type,device_name,is_on",
            "sensor_id,sensor_type,sensor_name,room_name,reading,active",
            "device_id,device_name,power_watts,hours_used,energy_kwh,recorded_at",
            "room_name",
            "room_name,device_id",
            "event_type,details,created_at"
        };

        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);

            long id;

            try (PreparedStatement p = c.prepareStatement(
                    "INSERT INTO backup_snapshots(backup_name,created_at) VALUES(?,?)",
                    Statement.RETURN_GENERATED_KEYS)) {

                p.setString(1, name);
                p.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
                p.executeUpdate();

                try (ResultSet r = p.getGeneratedKeys()) {
                    if (!r.next()) {
                        throw new SQLException("Could not generate backup ID.");
                    }
                    id = r.getLong(1);
                }
            }

            for (int i = 0; i < tables.length; i++) {
                String sql = "INSERT INTO " + targets[i]
                        + "(backup_id," + cols[i] + ") "
                        + "SELECT " + id + "," + cols[i]
                        + " FROM " + tables[i];

                try (Statement s = c.createStatement()) {
                    s.executeUpdate(sql);
                }
            }

            c.commit();

            backupStack.push(name);
            enforceLimit();

            ActivityLog.getInstance().logBackupCreated(name);

            return name;

        } catch (SQLException e) {
            System.err.println("Database backup failed: " + e.getMessage());
            return null;
        }
    }

    public synchronized boolean restoreBackup(String name) {
        String[] targets = {
            "backup_devices", "backup_sensors", "backup_energy",
            "backup_rooms", "backup_room_devices", "backup_logs"
        };

        String[] live = {
            "devices", "sensors", "energy_records",
            "rooms", "room_devices", "activity_logs"
        };

        String[] cols = {
            "device_id,device_type,device_name,is_on",
            "sensor_id,sensor_type,sensor_name,room_name,reading,active",
            "device_id,device_name,power_watts,hours_used,energy_kwh,recorded_at",
            "room_name",
            "room_name,device_id",
            "event_type,details,created_at"
        };

        try (Connection c = Database.getConnection()) {
            long id;

            try (PreparedStatement p = c.prepareStatement(
                    "SELECT backup_id FROM backup_snapshots WHERE backup_name=?")) {

                p.setString(1, name);

                try (ResultSet r = p.executeQuery()) {
                    if (!r.next()) {
                        return false;
                    }
                    id = r.getLong(1);
                }
            }

            c.setAutoCommit(false);

            try (Statement s = c.createStatement()) {
                s.executeUpdate("DELETE FROM room_devices");
                s.executeUpdate("DELETE FROM rooms");
                s.executeUpdate("DELETE FROM devices");
                s.executeUpdate("DELETE FROM sensors");
                s.executeUpdate("DELETE FROM energy_records");
                s.executeUpdate("DELETE FROM activity_logs");
            }

            for (int i = 0; i < targets.length; i++) {
                String query = "INSERT INTO " + live[i]
                        + "(" + cols[i] + ") SELECT " + cols[i]
                        + " FROM " + targets[i]
                        + " WHERE backup_id=" + id;

                try (Statement s = c.createStatement()) {
                    s.executeUpdate(query);
                }
            }

            c.commit();

            ActivityLog.getInstance().logDataRestored(name);

            return true;

        } catch (SQLException e) {
            System.err.println("Database restore failed: " + e.getMessage());
            return false;
        }
    }

    public synchronized boolean restoreLatestBackup() {
        String name = backupStack.peek();

        if (name == null) {
            System.out.println("No backups available.");
            return false;
        }

        return restoreBackup(name);
    }

    public boolean verifyBackup(String name) {
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "SELECT 1 FROM backup_snapshots WHERE backup_name=?")) {

            p.setString(1, name);

            try (ResultSet r = p.executeQuery()) {
                return r.next();
            }

        } catch (SQLException e) {
            return false;
        }
    }

    public synchronized List<String> listBackups() {
        List<String> backups = new ArrayList<>(backupStack);
        Collections.reverse(backups);
        return backups;
    }

    public synchronized String getLatestBackupName() {
        return backupStack.peek();
    }

    public void displayBackups() {
        List<String> backups = listBackups();

        System.out.println("\n===== DATABASE BACKUPS =====");

        if (backups.isEmpty()) {
            System.out.println("No backups found.");
        } else {
            for (String name : backups) {
                System.out.println(name);
            }
        }
    }

    public synchronized boolean deleteBackup(String name) {
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "SELECT backup_id FROM backup_snapshots WHERE backup_name=?")) {

            p.setString(1, name);

            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) {
                    return false;
                }

                long id = r.getLong(1);

                String[] tables = {
                    "backup_devices", "backup_sensors", "backup_energy",
                    "backup_rooms", "backup_room_devices", "backup_logs"
                };

                for (String table : tables) {
                    try (PreparedStatement d = c.prepareStatement(
                            "DELETE FROM " + table + " WHERE backup_id=?")) {
                        d.setLong(1, id);
                        d.executeUpdate();
                    }
                }
            }

            try (PreparedStatement d = c.prepareStatement(
                    "DELETE FROM backup_snapshots WHERE backup_name=?")) {
                d.setString(1, name);
                d.executeUpdate();
            }

            backupStack.remove(name);
            return true;

        } catch (SQLException e) {
            System.err.println(e.getMessage());
            return false;
        }
    }

    private void rebuildStack() {
        try (Connection c = Database.getConnection();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery(
                     "SELECT backup_name FROM backup_snapshots ORDER BY backup_id")) {

            while (r.next()) {
                backupStack.push(r.getString(1));
            }

        } catch (SQLException e) {
            System.err.println(e.getMessage());
        }
    }

    private void enforceLimit() {
        while (backupStack.size() > MAX_BACKUPS) {
            deleteBackup(backupStack.peekLast());
        }
    }

    // Original method retained for compatibility.
    public boolean startAutoBackup(long interval) {
        return startAutoBackup(interval, () -> {});
    }

    // New method: saves current data before each automatic backup.
    public boolean startAutoBackup(long interval, Runnable beforeBackup) {
        if (interval <= 0) {
            throw new IllegalArgumentException("Interval must be positive.");
        }

        if (beforeBackup == null) {
            throw new IllegalArgumentException(
                    "Backup preparation task cannot be null.");
        }

        synchronized (autoLock) {
            if (autoBackupThread != null && autoBackupThread.isAlive()) {
                return false;
            }

            autoBackupThread = new Thread(() -> {
                while (!Thread.currentThread().isInterrupted()) {
                    try {
                        Thread.sleep(interval);

                        beforeBackup.run();
                        createBackup();

                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;

                    } catch (RuntimeException e) {
                        System.err.println(
                                "Automatic backup preparation failed: "
                                + e.getMessage());
                    }
                }
            }, "AutoBackup");

            autoBackupThread.setDaemon(true);
            autoBackupThread.start();

            return true;
        }
    }

    public boolean stopAutoBackup() {
        Thread thread;

        synchronized (autoLock) {
            thread = autoBackupThread;
            autoBackupThread = null;
        }

        if (thread == null) {
            return false;
        }

        thread.interrupt();

        try {
            thread.join(3000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        return true;
    }

    public boolean isAutoBackupRunning() {
        synchronized (autoLock) {
            return autoBackupThread != null && autoBackupThread.isAlive();
        }
    }
}
