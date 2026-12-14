package com.homesync.service;

import com.homesync.data.Database;
import com.homesync.model.Device;
import com.homesync.model.Room;
import java.sql.*;
import java.util.HashMap;

public class RoomManager {
    private final HashMap<String,Room> rooms=new HashMap<>();
    public RoomManager(){Database.initialize();loadRooms();}
    private void loadRooms(){
        try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT room_name FROM rooms")){
            while(r.next())rooms.put(r.getString(1).toLowerCase(),new Room(r.getString(1)));
        }catch(SQLException e){System.err.println("Loading rooms failed: "+e.getMessage());}
        DeviceRepository repository = new DeviceRepository();
        try(Connection c=Database.getConnection();Statement s=c.createStatement();
            ResultSet r=s.executeQuery("SELECT room_name,device_id FROM room_devices")){
            while(r.next()){
                Room room=rooms.get(r.getString("room_name").toLowerCase());
                Device device=repository.findDevice(r.getInt("device_id"));
                if(room!=null&&device!=null)room.addDevice(device);
            }
        }catch(SQLException e){System.err.println("Loading room assignments failed: "+e.getMessage());}
    }
    public void addRoom(String name){
        if(name==null||name.trim().isEmpty()){System.out.println("Room name cannot be empty.");return;}
        String clean=name.trim(),key=clean.toLowerCase();if(rooms.containsKey(key)){System.out.println("Room already exists.");return;}
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("INSERT INTO rooms(room_name) VALUES(?)")){p.setString(1,clean);p.executeUpdate();rooms.put(key,new Room(clean));System.out.println(clean+" created successfully.");}
        catch(SQLException e){System.out.println("Could not create room: "+e.getMessage());}
    }
    public void assignDeviceToRoom(Device device,String roomName){
        if(device==null||roomName==null)return;Room room=rooms.get(roomName.trim().toLowerCase());
        if(room==null){System.out.println("Room not found. Create the room first.");return;}
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("INSERT IGNORE INTO room_devices(room_name,device_id) VALUES(?,?)")){
            p.setString(1,room.getRoomName());p.setInt(2,device.getDeviceId());p.executeUpdate();room.addDevice(device);
        }catch(SQLException e){System.out.println("Could not assign device: "+e.getMessage());}
    }
    public void removeDeviceFromRooms(int id){
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("DELETE FROM room_devices WHERE device_id=?")){p.setInt(1,id);p.executeUpdate();}
        catch(SQLException e){System.err.println(e.getMessage());}
        for(Room room:rooms.values())room.removeDevice(id);
    }
    public void displayRooms(){if(rooms.isEmpty()){System.out.println("No rooms created.");return;}for(Room room:rooms.values())room.displayRoomDetails();}
}
