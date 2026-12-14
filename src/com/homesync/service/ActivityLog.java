package com.homesync.service;

import com.homesync.data.Database;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class ActivityLog {
    private static final int MAX_HISTORY_IN_MEMORY=100;
    private static final DateTimeFormatter FORMAT=DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static ActivityLog sharedInstance;
    private final LinkedList<String> history=new LinkedList<>();
    public ActivityLog(){Database.initialize();loadHistoryFromDatabase();}
    public ActivityLog(String ignoredLegacyPath){this();}
    public static synchronized ActivityLog getInstance(){if(sharedInstance==null)sharedInstance=new ActivityLog();return sharedInstance;}

    public synchronized void log(String type,String details){
        LocalDateTime now=LocalDateTime.now();
        String entry=now.format(FORMAT)+" | "+type+" | "+details;
        history.addLast(entry);if(history.size()>MAX_HISTORY_IN_MEMORY)history.removeFirst();
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("INSERT INTO activity_logs(event_type,details,created_at) VALUES(?,?,?)")){
            p.setString(1,type);p.setString(2,details);p.setTimestamp(3,Timestamp.valueOf(now));p.executeUpdate();
        }catch(SQLException e){System.err.println("Activity log save failed: "+e.getMessage());}
    }
    public void log(String message){log("INFO",message);}
    public void logDeviceAdded(int id,String name){log("DEVICE_ADDED",name+" (ID "+id+") added");}
    public void logDeviceRemoved(int id){log("DEVICE_REMOVED","Device ID "+id+" removed");}
    public void logDeviceOn(int id,String name){log("DEVICE_ON",name+" (ID "+id+") turned ON");}
    public void logDeviceOff(int id,String name){log("DEVICE_OFF",name+" (ID "+id+") turned OFF");}
    public void logSensorUpdated(String name,double reading){log("SENSOR_UPDATE",name+" reading = "+reading);}
    public void logAutomationTriggered(String name){log("AUTOMATION","Rule triggered: "+name);}
    public void logEnergyReportGenerated(){log("ENERGY_REPORT","Energy report generated");}
    public void logBackupCreated(String name){log("BACKUP_CREATED","Backup "+name);}
    public void logDataRestored(String name){log("DATA_RESTORED","Data restored from "+name);}
    public synchronized List<String> getRecent(int count){List<String>a=new ArrayList<>();ListIterator<String>i=history.listIterator(history.size());while(i.hasPrevious()&&a.size()<count)a.add(i.previous());return a;}
    public synchronized int getHistorySize(){return history.size();}
    public List<String> search(String keyword){
        List<String>a=new ArrayList<>();
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("SELECT event_type,details,created_at FROM activity_logs WHERE LOWER(event_type) LIKE ? OR LOWER(details) LIKE ? ORDER BY log_id DESC")){
            String k="%"+keyword.toLowerCase()+"%";p.setString(1,k);p.setString(2,k);
            try(ResultSet r=p.executeQuery()){while(r.next())a.add(r.getTimestamp("created_at").toLocalDateTime().format(FORMAT)+" | "+r.getString(1)+" | "+r.getString(2));}
        }catch(SQLException e){System.err.println(e.getMessage());}return a;
    }
    public void displayRecent(int count){List<String>a=getRecent(count);System.out.println("\n===== ACTIVITY LOG (latest "+count+") =====");if(a.isEmpty()){System.out.println("No activity recorded yet.");return;}for(String x:a)System.out.println(x);}
    private synchronized void loadHistoryFromDatabase(){
        history.clear();
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("SELECT event_type,details,created_at FROM activity_logs ORDER BY log_id DESC LIMIT ?")){
            p.setInt(1,MAX_HISTORY_IN_MEMORY);try(ResultSet r=p.executeQuery()){List<String>rev=new ArrayList<>();while(r.next())rev.add(r.getTimestamp("created_at").toLocalDateTime().format(FORMAT)+" | "+r.getString(1)+" | "+r.getString(2));Collections.reverse(rev);history.addAll(rev);}
        }catch(SQLException e){System.err.println("Loading activity log failed: "+e.getMessage());}
    }
}
