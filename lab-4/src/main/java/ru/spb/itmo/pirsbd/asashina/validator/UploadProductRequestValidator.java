package ru.spb.itmo.pirsbd.asashina.validator;

import org.apache.commons.lang3.StringUtils;
import ru.spb.itmo.pirsbd.asashina.image.search.UploadProductRequest;

import java.util.ArrayList;
import java.util.List;

import static ru.spb.itmo.pirsbd.asashina.validator.ValidatorUtils.validateImage;

public class UploadProductRequestValidator {

    public static List<String> validate(UploadProductRequest request) {
        List<String> errors = new ArrayList<>();
        if (request.getImageData().isEmpty()) {
            errors.add("image_data must not be empty");
        }

        var name = request.getName();
        if (StringUtils.isBlank(name)) {
            errors.add("name must not be blank");
        }

        var description = request.getDescription();
        if (StringUtils.isBlank(description)) {
            errors.add("description must not be empty");
        }

        var price = request.getPrice();
        if (price <= 0) {
            errors.add("price must be greater than 0");
        }
        if (Float.isNaN(price) || Float.isInfinite(price)) {
            errors.add("price must be a valid number");
        }

        var imageValidationResult = validateImage(request.getImageData());
        errors.addAll(imageValidationResult);
        return errors;
    }

}
