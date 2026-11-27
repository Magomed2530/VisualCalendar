package org.example.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
/*
Хеширование - это одностороння функция (из хеша обратно пароль не получить)
При сравнивании паролей сравниваются их хеши
 */
public final class PasswordHasher {

    // SecureRandom - криптостойкий генератор случайных чисел для создания "Соли"
    /*
    Соль — это случайная строка (16 байт), которая добавляется к паролю перед хешированием.
    Чтобы у пользователей с одинаковым паролем были разные хеши.
     */
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int ITERATIONS = 600_000;
    // длина итогового хеша в битах 265бит = 32 байта
    private static final int KEY_BITS = 256;

    private PasswordHasher() {
    }

    public static String hash(String password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);

        char[] passwordChars = password.toCharArray();
        // PBEKeySpec - объект коробка, содержит пароль(в виде байтов), соль, кол-во итераций, длину ключа
        // Он передается в криптографический алгоритм
        PBEKeySpec spec = new PBEKeySpec(passwordChars, salt, ITERATIONS, KEY_BITS);
        try {
            /* PBKDF2WithHmacSHA256 — это название алгоритма.
            Он берет пароль + соль и прогоняет их через HMAC-SHA256 600 000 раз.
            Результат — массив байтов (32 байта).
            Восстановить пароль из этих 32 байт математически невозможно.
             */
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            /*
            В бд нельзя сохранить массив байтов, там текстовое поле, кодируем байты в Base64(текст).

             */
            Base64.Encoder encoder = Base64.getEncoder();
            return "pbkdf2-sha256$" + ITERATIONS + "$"
                    + encoder.encodeToString(salt) + "$" + encoder.encodeToString(hash);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Не удалось вычислить хеш пароля", exception);
        } finally {
            // у PBEKeySpec есть копия passwordChars;
            // clearPassword() затирает элементы массива пустыми строками и удаляет у той переменной ссылку на тот массив
            spec.clearPassword();
            // затираем нулями элементы массива passwordChars (он в моем методе)
            Arrays.fill(passwordChars, '\0');
        }
    }
}