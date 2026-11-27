package cn.edu.nwpu.homesphere.device;

/** 创建 {@link BathroomScale} 的具体工厂。 */
public final class BathroomScaleFactory extends DeviceFactory {
    /** {@inheritDoc} */
    @Override
    protected Device createProduct(int id, String name, Manufacturer manufacturer) {
        return new BathroomScale(id, name, manufacturer);
    }
}
