package cn.edu.nwpu.homesphere.device;

/** 创建 {@link SmartLock} 的具体工厂。 */
public final class SmartLockFactory extends DeviceFactory {
    /** {@inheritDoc} */
    @Override
    protected Device createProduct(int id, String name, Manufacturer manufacturer) {
        return new SmartLock(id, name, manufacturer);
    }
}
