package cn.edu.nwpu.homesphere.user;

/**
 * HomeSphere 家庭成员及登录身份。
 *
 * <p>用户 ID 在家庭范围内唯一。凭据字段仅用于当前教学示例的登录流程，真实系统
 * 不应以明文密码保存或向日志暴露凭据。</p>
 */
public class User {
    /** 家庭成员唯一 ID。 */
    private int userId;
    /** 登录用户名。 */
    private String loginName;
    /** 登录密码（教学示例中的明文凭据）。 */
    private String loginPassword;
    /** 用户真实姓名或展示名称。 */
    private String userName;
    /** 联系邮箱。 */
    private String email;
    /** 是否为家庭管理员。 */
    private boolean isAdmin;

    /**
     * 创建普通家庭成员。
     * @param userId 用户 ID
     * @param loginName 登录名
     * @param loginPassword 登录密码
     * @param userName 展示姓名
     * @param email 联系邮箱
     */
    public User(int userId, String loginName, String loginPassword, String userName, String email) {
        this.userId = userId;
        this.loginName = loginName;
        this.loginPassword = loginPassword;
        this.userName = userName;
        this.email = email;
    }
    /** @return 用户 ID */
    public int getUserId() { return userId; }
    /** @param userId 用户 ID */
    public void setUserId(int userId) { this.userId = userId; }
    /** @return 登录名 */
    public String getLoginName() { return loginName; }
    /** @param loginName 登录名 */
    public void setLoginName(String loginName) { this.loginName = loginName; }
    /** @return 登录密码 */
    public String getLoginPassword() { return loginPassword; }
    /** @param loginPassword 登录密码 */
    public void setLoginPassword(String loginPassword) { this.loginPassword = loginPassword; }
    /** @return 展示姓名 */
    public String getUserName() { return userName; }
    /** @param userName 展示姓名 */
    public void setUserName(String userName) { this.userName = userName; }
    /** @return 联系邮箱 */
    public String getEmail() { return email; }
    /** @param email 联系邮箱 */
    public void setEmail(String email) { this.email = email; }
    /** @return 是否为管理员 */
    public boolean isAdmin() { return isAdmin; }
    /** @param admin 管理员标记 */
    public void setAdmin(boolean admin) { isAdmin = admin; }

    /**
     * 判断用户身份是否相同。
     *
     * @param obj 待比较对象
     * @return 对象为另一个 {@code User} 且用户 ID 相同则返回 {@code true}
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        return userId == ((User) obj).userId;
    }

    /**
     * 根据用户 ID 计算散列值，与 {@link #equals(Object)} 保持一致。
     *
     * @return 用户 ID 的散列值
     */
    @Override
    public int hashCode() {
        return Integer.hashCode(userId);
    }

    /** @return 不包含密码的安全用户描述 */
    @Override public String toString() {
        return "User{userId=" + userId + ", loginName='" + loginName + "', userName='"
                + userName + "', email='" + email + "', isAdmin=" + isAdmin + "}";
    }
}
