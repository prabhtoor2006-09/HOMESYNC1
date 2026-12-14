package com.homesync.service;

import com.homesync.data.Database;
import com.homesync.model.*;
import java.sql.*;
import java.util.*;

public class SensorRepository {
    public SensorRepository(){Database.initialize();}
    public SensorRepository(String ignoredLegacyPath){this();}
    public boolean saveSensor(Sensor s){
        if(s==null||s.getSensorId()<=0)return false;
        String q="INSERT INTO sensors(sensor_id,sensor_type,sensor_name,room_name,reading,active) VALUES(?,?,?,?,?,?) ON DUPLICATE KEY UPDATE sensor_type=VALUES(sensor_type),sensor_name=VALUES(sensor_name),room_name=VALUES(room_name),reading=VALUES(reading),active=VALUES(active)";
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement(q)){p.setInt(1,s.getSensorId());p.setString(2,s.getClass().getSimpleName());p.setString(3,s.getSensorName());p.setString(4,s.getRoomName());p.setDouble(5,s.getCurrentReading());p.setBoolean(6,s.isActive());p.executeUpdate();return true;}catch(SQLException e){System.err.println("Saving sensor failed: "+e.getMessage());return false;}
    }
    public boolean saveAll(ArrayList<Sensor> list){try(Connection c=Database.getConnection()){c.setAutoCommit(false);try(Statement s=c.createStatement()){s.executeUpdate("DELETE FROM sensors");}for(Sensor x:list)saveSensorOn(c,x);c.commit();return true;}catch(SQLException e){System.err.println("Saving sensors failed: "+e.getMessage());return false;}}
    private void saveSensorOn(Connection c,Sensor s)throws SQLException{try(PreparedStatement p=c.prepareStatement("INSERT INTO sensors VALUES(?,?,?,?,?,?)")){p.setInt(1,s.getSensorId());p.setString(2,s.getClass().getSimpleName());p.setString(3,s.getSensorName());p.setString(4,s.getRoomName());p.setDouble(5,s.getCurrentReading());p.setBoolean(6,s.isActive());p.executeUpdate();}}
    private Sensor map(ResultSet r)throws SQLException{int id=r.getInt("sensor_id");String t=r.getString("sensor_type");Sensor s;switch(t){case "TemperatureSensor":s=new TemperatureSensor(id,r.getString("sensor_name"),r.getString("room_name"));break;case "MotionSensor":s=new MotionSensor(id,r.getString("sensor_name"),r.getString("room_name"));break;case "BrightnessSensor":s=new BrightnessSensor(id,r.getString("sensor_name"),r.getString("room_name"));break;default:return null;}s.setCurrentReading(r.getDouble("reading"));s.setActive(r.getBoolean("active"));return s;}
    public ArrayList<Sensor> loadSensors(){ArrayList<Sensor>a=new ArrayList<>();try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT * FROM sensors ORDER BY sensor_id")){while(r.next()){Sensor x=map(r);if(x!=null)a.add(x);}}catch(SQLException e){System.err.println("Loading sensors failed: "+e.getMessage());}return a;}
    public int restoreInto(SensorManager m){int n=0;for(Sensor s:loadSensors())if(m.searchSensor(s.getSensorId())==null){m.addSensor(s);n++;}return n;}
    public Sensor findSensor(int id){try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("SELECT * FROM sensors WHERE sensor_id=?")){p.setInt(1,id);try(ResultSet r=p.executeQuery()){return r.next()?map(r):null;}}catch(SQLException e){return null;}}
    public ArrayList<Sensor> searchSensors(String k){ArrayList<Sensor>a=new ArrayList<>();try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("SELECT * FROM sensors WHERE LOWER(sensor_name) LIKE ? OR LOWER(room_name) LIKE ? OR LOWER(sensor_type) LIKE ?")){String v="%"+k.toLowerCase()+"%";p.setString(1,v);p.setString(2,v);p.setString(3,v);try(ResultSet r=p.executeQuery()){while(r.next())a.add(map(r));}}catch(SQLException e){System.err.println(e.getMessage());}return a;}
    public boolean updateSensor(Sensor s){return saveSensor(s);}
    public boolean updateReading(int id,double value){Sensor s=findSensor(id);if(s==null||!Double.isFinite(value))return false;s.setCurrentReading(value);return saveSensor(s);}
    public boolean deleteSensor(int id){try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("DELETE FROM sensors WHERE sensor_id=?")){p.setInt(1,id);return p.executeUpdate()>0;}catch(SQLException e){return false;}}
    public int countSavedSensors(){try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT COUNT(*) FROM sensors")){r.next();return r.getInt(1);}catch(SQLException e){return 0;}}
}
