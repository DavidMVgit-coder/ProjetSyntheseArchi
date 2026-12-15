package player.infrastructure;

import com.password4j.Argon2Function;
import com.password4j.Password;
import com.password4j.types.Argon2;
import player.application.port.PasswordHasher;
import player.domain.PasswordHash;
import player.domain.RawPassword;

public class Argon2PasswordHasher implements PasswordHasher {

    private static final int KIBIBYTES_PER_MEBIBYTE = 1024;
    private static final int MEMORY_MEBIBYTES = 19;
    private static final int MEMORY_KIBIBYTES = MEMORY_MEBIBYTES * KIBIBYTES_PER_MEBIBYTE;
    private static final int ITERATIONS = 2;
    private static final int PARALLELISM = 1;
    private static final int HASH_LENGTH_BYTES = 32;
    private static final int SALT_LENGTH_BYTES = 16;
    private static final Argon2Function ARGON2 = Argon2Function.getInstance(
            MEMORY_KIBIBYTES, ITERATIONS, PARALLELISM, HASH_LENGTH_BYTES, Argon2.ID);

    @Override
    public PasswordHash hash(RawPassword password) {
        String hash = Password.hash(password.getValue()).addRandomSalt(SALT_LENGTH_BYTES).with(ARGON2).getResult();
        return new PasswordHash(hash);
    }

    @Override
    public boolean matches(RawPassword password, PasswordHash hash) {
        return Password.check(password.getValue(), hash.value())
                .with(Argon2Function.getInstanceFromHash(hash.value()));
    }
}
