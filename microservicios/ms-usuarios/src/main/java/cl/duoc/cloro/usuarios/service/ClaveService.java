package cl.duoc.cloro.usuarios.service;

import org.springframework.stereotype.Service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** Hash de claves con PBKDF2-HMAC-SHA256 y sal aleatoria (sin dependencias externas). */
@Service
public class ClaveService {

    private static final int ITERACIONES = 120_000;
    private static final int BITS_HASH = 256;
    private static final int BYTES_SAL = 16;

    private final SecureRandom azar = new SecureRandom();

    public String nuevaSal() {
        byte[] sal = new byte[BYTES_SAL];
        azar.nextBytes(sal);
        return Base64.getEncoder().encodeToString(sal);
    }

    public String hash(String clave, String salBase64) {
        try {
            PBEKeySpec spec = new PBEKeySpec(
                    clave.toCharArray(), Base64.getDecoder().decode(salBase64), ITERACIONES, BITS_HASH);
            byte[] bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(bytes);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo calcular el hash de la clave", e);
        }
    }

    public boolean coincide(String clave, String salBase64, String hashEsperado) {
        byte[] a = hash(clave, salBase64).getBytes();
        byte[] b = hashEsperado.getBytes();
        return MessageDigest.isEqual(a, b); // comparación en tiempo constante
    }

    /** Código numérico de 6 dígitos para recuperar la clave. */
    public String nuevoCodigo() {
        return String.format("%06d", azar.nextInt(1_000_000));
    }
}
