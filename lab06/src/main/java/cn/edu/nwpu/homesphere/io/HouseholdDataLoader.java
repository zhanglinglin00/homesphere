package cn.edu.nwpu.homesphere.io;

import cn.edu.nwpu.homesphere.automation.AutomationScene;
import cn.edu.nwpu.homesphere.automation.DeviceAction;
import cn.edu.nwpu.homesphere.device.AirConditioner;
import cn.edu.nwpu.homesphere.device.Device;
import cn.edu.nwpu.homesphere.device.DeviceType;
import cn.edu.nwpu.homesphere.device.LightBulb;
import cn.edu.nwpu.homesphere.device.Manufacturer;
import cn.edu.nwpu.homesphere.device.SmartLock;
import cn.edu.nwpu.homesphere.household.Household;
import cn.edu.nwpu.homesphere.household.Room;
import cn.edu.nwpu.homesphere.user.User;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads household.dat and constructs a fully validated domain object graph.
 */
public final class HouseholdDataLoader {
    private static final Set<String> SUPPORTED_RECORDS = Set.of(
            "Household", "Room", "User", "Manufacturer", "AirConditioner", "LightBulb",
            "SmartLock", "AutomationScene");

    /**
     * Loads UTF-8 records from a file.
     *
     * @param path data file
     * @return the assembled household
     * @throws IOException if the file cannot be read or validated
     */
    public Household load(Path path) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return load(reader);
        }
    }

    /**
     * Loads records from a reader. The caller remains responsible for closing it.
     *
     * @param source input reader
     * @return the assembled household
     * @throws IOException if reading or validating the records fails
     */
    public Household load(Reader source) throws IOException {
        BufferedReader reader = source instanceof BufferedReader buffered
                ? buffered : new BufferedReader(source);
        List<ParsedLine> lines = parseLines(reader);
        Map<String, List<ParsedLine>> records = groupRecords(lines);

        List<ParsedLine> householdLines = records.get("Household");
        if (householdLines.size() != 1) {
            int line = householdLines.size() > 1 ? householdLines.get(1).number : 0;
            throw error(line, "文件必须且只能包含一条 Household 记录");
        }

        ParsedLine householdLine = householdLines.get(0);
        Household household = buildHousehold(householdLine);
        Map<Integer, User> users = buildUsers(records.get("User"));
        User admin = resolveAdmin(householdLine, users);
        household.setAdmin(admin);
        Map<Integer, Room> rooms = buildRooms(records.get("Room"), household);
        Map<Integer, Manufacturer> manufacturers = buildManufacturers(records.get("Manufacturer"));
        Map<Integer, Device> devices = buildDevices(records, rooms, manufacturers);
        buildScenes(records.get("AutomationScene"), household, devices);
        return household;
    }

    private static List<ParsedLine> parseLines(BufferedReader reader) throws IOException {
        List<ParsedLine> lines = new ArrayList<>();
        String text;
        int number = 0;
        while ((text = reader.readLine()) != null) {
            number++;
            if (number == 1 && text.startsWith("\uFEFF")) {
                text = text.substring(1);
            }
            if (text.isBlank()) {
                continue;
            }
            try {
                ObjectRecord record = ObjectLineParser.parse(text);
                if (!SUPPORTED_RECORDS.contains(record.getTypeName())) {
                    throw new IllegalArgumentException("未知记录类型 '" + record.getTypeName() + "'");
                }
                lines.add(new ParsedLine(number, text, record));
            } catch (IllegalArgumentException exception) {
                throw error(number, exception.getMessage(), exception);
            }
        }
        if (lines.isEmpty()) {
            throw error(0, "数据文件为空");
        }
        return lines;
    }

    private static Map<String, List<ParsedLine>> groupRecords(List<ParsedLine> lines) {
        Map<String, List<ParsedLine>> grouped = new LinkedHashMap<>();
        for (String type : SUPPORTED_RECORDS) {
            grouped.put(type, new ArrayList<>());
        }
        for (ParsedLine line : lines) {
            grouped.get(line.record.getTypeName()).add(line);
        }
        return grouped;
    }

    private static Household buildHousehold(ParsedLine line) throws DataLoadException {
        try {
            ObjectRecord record = line.record;
            requireFields(record, "householdId", "address", "adminId");
            int id = positiveId(record, "householdId");
            String address = requireText(record, "address");
            positiveId(record, "adminId");
            return new Household(id, address);
        } catch (IllegalArgumentException exception) {
            throw error(line, exception.getMessage(), exception);
        }
    }

    private static Map<Integer, User> buildUsers(List<ParsedLine> lines) throws DataLoadException {
        Map<Integer, User> users = new LinkedHashMap<>();
        for (ParsedLine line : lines) {
            try {
                ObjectRecord record = line.record;
                requireFields(record, "userId", "username", "email", "isAdmin");
                int id = positiveId(record, "userId");
                String username = requireText(record, "username");
                String email = requireText(record, "email");
                User user = new User(id, username, "", username, email);
                user.setAdmin(record.getBoolean("isAdmin"));
                putUnique(users, id, user, "用户");
            } catch (IllegalArgumentException exception) {
                throw error(line, exception.getMessage(), exception);
            }
        }
        return users;
    }

    private static User resolveAdmin(ParsedLine householdLine, Map<Integer, User> users)
            throws DataLoadException {
        int adminId;
        try {
            adminId = householdLine.record.getInt("adminId");
        } catch (IllegalArgumentException exception) {
            throw error(householdLine, exception.getMessage(), exception);
        }
        User admin = users.get(adminId);
        if (admin == null) {
            throw error(householdLine, "adminId 引用不存在的用户: " + adminId);
        }
        if (!admin.isAdmin()) {
            throw error(householdLine, "adminId 对应的用户未标记为管理员: " + adminId);
        }
        for (User user : users.values()) {
            if (user != admin && user.isAdmin()) {
                throw error(householdLine, "用户 " + user.getUserId()
                        + " 被标记为管理员，但 household.adminId=" + adminId);
            }
        }
        return admin;
    }

    private static Map<Integer, Room> buildRooms(List<ParsedLine> lines, Household household)
            throws DataLoadException {
        Map<Integer, Room> rooms = new LinkedHashMap<>();
        for (ParsedLine line : lines) {
            try {
                ObjectRecord record = line.record;
                requireFields(record, "roomId", "name", "area");
                int id = positiveId(record, "roomId");
                String name = requireText(record, "name");
                double area = record.getDouble("area");
                if (area <= 0) {
                    throw new IllegalArgumentException("area 必须大于 0");
                }
                Room room = new Room(id, name, area);
                putUnique(rooms, id, room, "房间");
                household.addRoom(room);
            } catch (IllegalArgumentException exception) {
                throw error(line, exception.getMessage(), exception);
            }
        }
        return rooms;
    }

    private static Map<Integer, Manufacturer> buildManufacturers(List<ParsedLine> lines)
            throws DataLoadException {
        Map<Integer, Manufacturer> manufacturers = new LinkedHashMap<>();
        for (ParsedLine line : lines) {
            try {
                ObjectRecord record = line.record;
                requireFields(record, "manufacturerId", "name", "protocols");
                int id = positiveId(record, "manufacturerId");
                Manufacturer manufacturer = new Manufacturer(id,
                        requireText(record, "name"), requireText(record, "protocols"));
                putUnique(manufacturers, id, manufacturer, "制造商");
            } catch (IllegalArgumentException exception) {
                throw error(line, exception.getMessage(), exception);
            }
        }
        return manufacturers;
    }

    private static Map<Integer, Device> buildDevices(
            Map<String, List<ParsedLine>> records,
            Map<Integer, Room> rooms,
            Map<Integer, Manufacturer> manufacturers) throws DataLoadException {
        Map<Integer, Device> devices = new LinkedHashMap<>();
        for (String type : List.of("AirConditioner", "LightBulb", "SmartLock")) {
            for (ParsedLine line : records.get(type)) {
                try {
                    Device device = buildDevice(line.record, rooms, manufacturers);
                    putUnique(devices, device.getDeviceId(), device, "设备");
                    device.getManufacturer().addDevice(device);
                    rooms.get(line.record.getInt("roomId")).addDevice(device);
                } catch (IllegalArgumentException exception) {
                    throw error(line, exception.getMessage(), exception);
                }
            }
        }
        return devices;
    }

    private static Device buildDevice(
            ObjectRecord record, Map<Integer, Room> rooms, Map<Integer, Manufacturer> manufacturers) {
        int id = positiveId(record, "deviceId");
        String name = requireText(record, "name");
        int manufacturerId = positiveId(record, "manufacturerId");
        int roomId = positiveId(record, "roomId");
        Manufacturer manufacturer = manufacturers.get(manufacturerId);
        if (manufacturer == null) {
            throw new IllegalArgumentException("manufacturerId 引用不存在的制造商: " + manufacturerId);
        }
        if (!rooms.containsKey(roomId)) {
            throw new IllegalArgumentException("roomId 引用不存在的房间: " + roomId);
        }

        Device device;
        switch (record.getTypeName()) {
            case "AirConditioner" -> {
                requireFields(record, "deviceId", "name", "manufacturerId", "currTemp", "targetTemp", "roomId");
                AirConditioner airConditioner = (AirConditioner) manufacturer.createDevice(
                        DeviceType.AIR_CONDITIONER, id, name);
                airConditioner.setCurrTemp(record.getDouble("currTemp"));
                airConditioner.setTargetTemp(record.getDouble("targetTemp"));
                device = airConditioner;
            }
            case "LightBulb" -> {
                requireFields(record, "deviceId", "name", "manufacturerId", "brightness", "colorTemp", "roomId");
                LightBulb lightBulb = (LightBulb) manufacturer.createDevice(DeviceType.LIGHT_BULB, id, name);
                lightBulb.setBrightness(record.getInt("brightness"));
                lightBulb.setColorTemp(record.getInt("colorTemp"));
                device = lightBulb;
            }
            case "SmartLock" -> {
                requireFields(record, "deviceId", "name", "manufacturerId", "isLocked", "batteryLevel", "roomId");
                SmartLock smartLock = (SmartLock) manufacturer.createDevice(DeviceType.SMART_LOCK, id, name);
                smartLock.setLocked(record.getBoolean("isLocked"));
                smartLock.setBatteryLevel(record.getInt("batteryLevel"));
                device = smartLock;
            }
            default -> throw new IllegalArgumentException("不支持的设备记录类型: " + record.getTypeName());
        }
        device.getRunningLog().clear();
        return device;
    }

    private static void buildScenes(
            List<ParsedLine> lines, Household household, Map<Integer, Device> devices)
            throws DataLoadException {
        Set<Integer> sceneIds = new HashSet<>();
        for (ParsedLine line : lines) {
            try {
                ObjectRecord record = line.record;
                requireFields(record, "sceneId", "name", "description", "actions");
                int id = positiveId(record, "sceneId");
                if (!sceneIds.add(id)) {
                    throw new IllegalArgumentException("场景 ID 重复: " + id);
                }
                AutomationScene scene = new AutomationScene(
                        id, requireText(record, "name"), record.require("description"));
                for (ObjectRecord actionRecord : ObjectLineParser.parseArray(record.require("actions"))) {
                    if (!"DeviceAction".equals(actionRecord.getTypeName())) {
                        throw new IllegalArgumentException(
                                "actions 中只允许 DeviceAction，实际为 " + actionRecord.getTypeName());
                    }
                    requireFields(actionRecord, "command", "parameters", "deviceId");
                    String command = requireText(actionRecord, "command");
                    String parameters = actionRecord.require("parameters");
                    int deviceId = positiveId(actionRecord, "deviceId");
                    Device device = devices.get(deviceId);
                    if (device == null) {
                        throw new IllegalArgumentException("动作引用不存在的设备 deviceId=" + deviceId);
                    }
                    validateAction(command, parameters, device);
                    scene.addAction(new DeviceAction(command, parameters, device));
                }
                household.addAutoScene(scene);
            } catch (IllegalArgumentException exception) {
                throw error(line, exception.getMessage(), exception);
            }
        }
    }

    private static void validateAction(String command, String parameters, Device device) {
        switch (command) {
            case "powerOn", "powerOff" -> {
                if (!parameters.isEmpty()) {
                    throw new IllegalArgumentException(command + " 不接受参数");
                }
            }
            case "setTemperature" -> {
                if (!(device instanceof AirConditioner)) {
                    throw new IllegalArgumentException("setTemperature 目标必须是 AirConditioner");
                }
                double value = parseDoubleParameter(command, parameters);
                if (value < 16 || value > 32) {
                    throw new IllegalArgumentException("setTemperature 参数必须在 16 至 32 之间");
                }
            }
            case "setBrightness" -> {
                if (!(device instanceof LightBulb)) {
                    throw new IllegalArgumentException("setBrightness 目标必须是 LightBulb");
                }
                int value = parseIntParameter(command, parameters);
                if (value < 0 || value > 100) {
                    throw new IllegalArgumentException("setBrightness 参数必须在 0 至 100 之间");
                }
            }
            case "setColorTemp" -> {
                if (!(device instanceof LightBulb)) {
                    throw new IllegalArgumentException("setColorTemp 目标必须是 LightBulb");
                }
                int value = parseIntParameter(command, parameters);
                if (value < 2300 || value > 7000) {
                    throw new IllegalArgumentException("setColorTemp 参数必须在 2300 至 7000 之间");
                }
            }
            case "setLocked" -> {
                if (!(device instanceof SmartLock)) {
                    throw new IllegalArgumentException("setLocked 目标必须是 SmartLock");
                }
                if (!"true".equalsIgnoreCase(parameters) && !"false".equalsIgnoreCase(parameters)) {
                    throw new IllegalArgumentException("setLocked 参数必须为 true 或 false");
                }
            }
            default -> throw new IllegalArgumentException("不支持的设备命令: " + command);
        }
    }

    private static double parseDoubleParameter(String command, String value) {
        try {
            double number = Double.parseDouble(value);
            if (!Double.isFinite(number)) {
                throw new NumberFormatException();
            }
            return number;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(command + " 参数不是有效数值: " + value, exception);
        }
    }

    private static int parseIntParameter(String command, String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(command + " 参数不是有效整数: " + value, exception);
        }
    }

    private static int positiveId(ObjectRecord record, String name) {
        int id = record.getInt(name);
        if (id <= 0) {
            throw new IllegalArgumentException(name + " 必须为正整数");
        }
        return id;
    }

    private static String requireText(ObjectRecord record, String name) {
        String value = record.require(name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " 不能为空");
        }
        return value;
    }

    private static void requireFields(ObjectRecord record, String... expected) {
        Set<String> fields = Set.of(expected);
        for (String field : expected) {
            record.require(field);
        }
        for (String actual : record.getAttributes().keySet()) {
            if (!fields.contains(actual)) {
                throw new IllegalArgumentException("未知属性 '" + actual + "'");
            }
        }
    }

    private static <T> void putUnique(Map<Integer, T> target, int id, T value, String label) {
        if (target.putIfAbsent(id, value) != null) {
            throw new IllegalArgumentException(label + " ID 重复: " + id);
        }
    }

    private static DataLoadException error(ParsedLine line, String message, Throwable cause) {
        return error(line.number, message, cause);
    }

    private static DataLoadException error(ParsedLine line, String message) {
        return error(line.number, message, null);
    }

    private static DataLoadException error(int line, String message) {
        return new DataLoadException(line, message, null);
    }

    private static DataLoadException error(int line, String message, Throwable cause) {
        return new DataLoadException(line, message, cause);
    }

    private record ParsedLine(int number, String text, ObjectRecord record) {
    }
}
