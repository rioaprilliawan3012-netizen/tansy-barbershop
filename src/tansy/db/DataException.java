package tansy.db;

/** Kesalahan data/database dengan pesan yang aman ditampilkan ke pengguna. */
public class DataException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DataException(String message) {
        super(message);
    }

    public DataException(String message, Throwable cause) {
        super(message, cause);
    }
}
