package cn.edu.nwpu.homesphere.household;

import cn.edu.nwpu.homesphere.automation.AutomationScene;
import cn.edu.nwpu.homesphere.device.Device;
import cn.edu.nwpu.homesphere.user.User;

import java.util.List;
import java.util.ArrayList;
import java.util.Iterator;  

/**
 * 家庭实体类，代表智能家居系统中的一个家庭单元
 * 
 * <p>包含家庭基本信息、房间管理、用户管理、自动化场景管理等功能。</p>
 */
public class Household {
    /** 家庭唯一标识符 */
    private int householdId;
    
    /** 家庭住址 */
    private String address;
    
    /** 家庭包含的房间列表 */
    private List<Room> rooms = new ArrayList<>();
    
    /** 家庭关联的用户列表 */
    private List<User> users = new ArrayList<>();
    
    /** 家庭自动化场景列表 */
    private List<AutomationScene> autoScenes = new ArrayList<>();
    
    /** 家庭管理员用户 */
    private User admin;

    /**
     * 默认构造函数
     */
    public Household() {
        // 默认构造函数
    }

    /**
     * 带参数的构造函数
     * @param householdId 家庭唯一标识符
     * @param address 家庭物理地址
     */
    public Household(int householdId, String address) {
        this.householdId = householdId;
        this.address = address;
    }

    // 属性访问方法
    /**
     * 获取家庭唯一标识符
     * @return 家庭ID
     */
    public int getHouseholdId() {
        return householdId;
    }

    /**
     * 设置家庭唯一标识符
     * @param householdId 新的家庭ID
     */
    public void setHouseholdId(int householdId) {
        this.householdId = householdId;
    }

    /**
     * 获取家庭住址
     * @return 家庭物理地址
     */
    public String getAddress() {
        return address;
    }

    /**
     * 设置家庭住址
     * @param address 新的家庭地址
     */
    public void setAddress(String address) {
        this.address = address;
    }

    /**
     * 获取家庭管理员
     * @return 管理员用户对象
     */
    public User getAdmin() {
        return admin;
    }

    /**
     * 设置家庭管理员
     * @param admin 新的管理员用户对象
     */
    public void setAdmin(User admin) {
        if (this.admin != null && this.admin != admin) {
            this.admin.setAdmin(false);
        }
        this.admin = admin;
        if (admin != null) {
            admin.setAdmin(true);
        }
    }

    /**
     * 添加房间到家庭
     * @param room 要添加的房间对象
     */
    public void addRoom(Room room) {
        rooms.add(room);
    }

    /**
     * 根据房间ID移除房间
     * @param roomId 要移除的房间ID
     */
    public void removeRoom(int roomId) {
        Iterator<Room> iterator = rooms.iterator();
        while (iterator.hasNext()) {
            Room room = iterator.next();
            if (room.getRoomId() == roomId) {
                iterator.remove();
                return;
            }
        }
    }

    /**
     * 获取家庭房间列表。
     * @return lab02 兼容的可修改房间列表
     */
    public List<Room> getRooms() {
        return this.rooms;
    }
    
    /**
     * 根据房间ID查找房间
     * @param roomId 要查找的房间ID
     * @return 找到的房间对象，若未找到则返回null
     */
    public Room getRoomById(int roomId) {
        for (Room room : rooms) {
            if (room.getRoomId() == roomId) {
                return room;
            }
        }
        return null; // 如果未找到，返回null
    }

    /**
     * 添加用户到家庭
     * @param user 要添加的用户对象
     */
    public void addUser(User user) {
        users.add(user);
    }

    /**
     * 根据用户ID移除用户
     * @param userId 要移除的用户ID
     */
    public void removeUser(int userId) {
        Iterator<User> iterator = users.iterator();
        while (iterator.hasNext()) {
            User user = iterator.next();
            if (user.getUserId() == userId) {
                iterator.remove();
                return;
            }
        }
    }

    /**
     * 获取家庭用户列表。
     * @return lab02 兼容的可修改用户列表
     */
    public List<User> getUsers() {
        return this.users;
    }

    /**
     * 添加自动化场景
     * @param autoScene 要添加的自动化场景对象
     */
    public void addAutoScene(AutomationScene autoScene) {
        autoScenes.add(autoScene);
    }

    /**
     * 根据场景ID移除自动化场景
     * @param sceneId 要移除的场景ID
     */
    public void removeAutoScene(int sceneId) {
        Iterator<AutomationScene> iterator = autoScenes.iterator();
        while (iterator.hasNext()) {
            AutomationScene scene = iterator.next();
            if (scene.getSceneId() == sceneId) {
                iterator.remove();
                return;
            }
        }
    }

    /**
     * 获取家庭自动化场景列表。
     * @return lab02 兼容的可修改场景列表
     */
    public List<AutomationScene> getAutoScenes() {
        return this.autoScenes;
    }

    /**
     * 获取家庭中所有设备的聚合列表
     * @return 包含所有房间设备的列表
     */
    public List<Device> listAllDevices() {
        List<Device> allDevices = new ArrayList<>();
        for (Room room : rooms) {
            allDevices.addAll(room.getDevices());
        }
        return allDevices;
    } 
    
    @Override
    public String toString() {
    	return "Household{" +
    			"householdId=" + householdId +
    			", address='" + address + '\'' +
    			", adminId=" + (admin == null ? "none" : admin.getUserId()) +
    			"}";
    }
}
