package cn.edu.nwpu.homesphere.device;

/** 创建 {@link AirConditioner} 的具体工厂。 */
public final class AirConditionerFactory extends DeviceFactory {
    /** {@inheritDoc} */
    @Override
    protected Device createProduct(int id, String name, Manufacturer manufacturer) {
        return new AirConditioner(id, name, manufacturer);
    }
}
