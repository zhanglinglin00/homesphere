package cn.edu.nwpu.homesphere.device;

import java.util.Objects;

/**
 * 工厂方法模式中的抽象创建者。
 *
 * <p>具体工厂通过覆写 {@link #createProduct(int, String, Manufacturer)} 决定产品类型；
 * 统一的公开方法为产品补充制造商关联，但不会反向登记产品到制造商集合。</p>
 */
public abstract class DeviceFactory {
    /**
     * 根据当前具体工厂创建设备。
     *
     * @param id 设备唯一标识
     * @param name 设备名称
     * @param manufacturer 创建该设备的制造商
     * @return 新设备
     */
    protected abstract Device createProduct(int id, String name, Manufacturer manufacturer);

    /**
     * 工厂方法入口。
     *
     * @param id 设备唯一标识
     * @param name 设备名称
     * @param manufacturer 制造商
     * @return 创建完成的设备
     */
    public final Device create(int id, String name, Manufacturer manufacturer) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("设备名称不能为空");
        }
        if (manufacturer == null) {
            throw new IllegalArgumentException("制造商不能为空");
        }
        Device product = Objects.requireNonNull(
                createProduct(id, name, manufacturer), "具体工厂不能返回空设备");
        product.setManufacturer(manufacturer);
        return product;
    }
}
