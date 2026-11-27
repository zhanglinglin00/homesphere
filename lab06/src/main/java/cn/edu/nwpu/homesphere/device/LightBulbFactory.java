package cn.edu.nwpu.homesphere.device;

/** 创建 {@link LightBulb} 的具体工厂。 */
public final class LightBulbFactory extends DeviceFactory {
    /** {@inheritDoc} */
    @Override
    protected Device createProduct(int id, String name, Manufacturer manufacturer) {
        return new LightBulb(id, name, manufacturer);
    }
}
