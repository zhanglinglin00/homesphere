package cn.edu.nwpu.homesphere.exception;

/**
 * 用户登录失败异常。
 * <p>
 * 当用户名不存在，或用户名与密码不匹配时抛出该异常。
 * </p>
 *
 */
public class InvalidUserException extends Exception {

	private static final long serialVersionUID = 1L;

	/**
	 * 构造一个不带详细信息的异常。
	 */
	public InvalidUserException() {
		super();
	}

	/**
	 * 构造一个带详细信息的异常。
	 *
	 * @param message 异常信息
	 */
	public InvalidUserException(String message) {
		super(message);
	}

	/**
	 * 构造一个带详细信息和原因的异常。
	 *
	 * @param message 异常信息
	 * @param cause   原因
	 */
	public InvalidUserException(String message, Throwable cause) {
		super(message, cause);
	}

	/**
	 * 构造一个带原因的异常。
	 *
	 * @param cause 原因
	 */
	public InvalidUserException(Throwable cause) {
		super(cause);
	}
}