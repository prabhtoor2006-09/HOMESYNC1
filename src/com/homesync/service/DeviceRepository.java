package com.homesync.service;

import com.homesync.data.Database;
import com.homesync.model.*;
import java.sql.*;
import java.util.*;

public class DeviceRepository {
    public DeviceRepository() { Database.initialize(); }
    public DeviceRepository(String ignoredLegacyPath) { this(); }

    public boolean saveDevice(Device d) {
        if (d == null) return false;
        String sql = "INSERT INTO devices(device_id,device_type,device_name,is_on) VALUES(?,?,?,?) ON DUPLICATE KEY UPDATE device_type=VALUES(device_type),device_name=VALUES(device_name),is_on=VALUES(is_on)";
        try (Connection c=Database.getConnection(); PreparedStatement p=c.prepareStatement(sql)) {
            p.setInt(1,d.getDeviceId()); p.setString(2,d.getClass().getSimpleName()); p.setString(3,d.getDeviceName()); p.setBoolean(4,d.isOn()); p.executeUpdate(); return true;
        } catch(SQLException e) { System.err.println("Saving device failed: "+e.getMessage()); return false; }
    }
    public boolean saveAll(List<Device> devices) {
        String sql="INSERT INTO devices(device_id,device_type,device_name,is_on) VALUES(?,?,?,?) ON DUPLICATE KEY UPDATE device_type=VALUES(device_type),device_name=VALUES(device_name),is_on=VALUES(is_on)";
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement(sql)){
            for(Device d:devices){p.setInt(1,d.getDeviceId());p.setString(2,d.getClass().getSimpleName());p.setString(3,d.getDeviceName());p.setBoolean(4,d.isOn());p.addBatch();}
            p.executeBatch();return true;
        }catch(SQLException e){System.err.println("Saving devices failed: "+e.getMessage());return false;}
    }
    private Device map(ResultSet r)throws SQLException {
        int id=r.getInt("device_id"); String type=r.getString("device_type");
        Device d;
        switch(type){case "Light": d=DeviceFactory.createDevice(1,id,r.getString("device_name"));break;case "AC":d=DeviceFactory.createDevice(2,id,r.getString("device_name"));break;case "Fan":d=DeviceFactory.createDevice(3,id,r.getString("device_name"));break;default:d=new Device(id,r.getString("device_name"));}
        if(r.getBoolean("is_on")) d.turnOn(); return d;
    }
    public ArrayList<Device> loadDevices(){
        ArrayList<Device> out=new ArrayList<>();
        try(Connection c=Database.getConnection(); Statement s=c.createStatement(); ResultSet r=s.executeQuery("SELECT * FROM devices ORDER BY device_id")){while(r.next())out.add(map(r));}
        catch(SQLException e){System.err.println("Loading devices failed: "+e.getMessage());} return out;
    }
    public int restoreInto(DeviceManager m){int n=0;for(Device d:loadDevices())if(m.searchDevice(d.getDeviceId())==null){m.addDevice(d);n++;}return n;}
    public Device findDevice(int id){try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("SELECT * FROM devices WHERE device_id=?")){p.setInt(1,id);try(ResultSet r=p.executeQuery()){return r.next()?map(r):null;}}catch(SQLException e){System.err.println(e.getMessage());return null;}}
    public ArrayList<Device> searchByName(String k){ArrayList<Device>a=new ArrayList<>();try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("SELECT * FROM devices WHERE LOWER(device_name) LIKE ?")){p.setString(1,"%"+k.toLowerCase()+"%");try(ResultSet r=p.executeQuery()){while(r.next())a.add(map(r));}}catch(SQLException e){System.err.println(e.getMessage());}return a;}
    public boolean updateDevice(Device d){return saveDevice(d);}
    public boolean deleteDevice(int id){try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("DELETE FROM devices WHERE device_id=?")){p.setInt(1,id);return p.executeUpdate()>0;}catch(SQLException e){System.err.println(e.getMessage());return false;}}
    public int countSavedDevices(){try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT COUNT(*) FROM devices")){r.next();return r.getInt(1);}catch(SQLException e){return 0;}}
}
