package ru.spb.itmo.pirsbd.asashina.validator;

import com.google.protobuf.ByteString;

import java.util.ArrayList;
import java.util.List;

public final class ValidatorUtils {

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    private ValidatorUtils() {

    }

    public static List<String> validateImage(ByteString imageBytes) {
        List<String> errors = new ArrayList<>();
        if (imageBytes.size() > MAX_FILE_SIZE) {
            errors.add("image_data size must be less than or equal to " + MAX_FILE_SIZE);
        }
        return errors;
    }

}
