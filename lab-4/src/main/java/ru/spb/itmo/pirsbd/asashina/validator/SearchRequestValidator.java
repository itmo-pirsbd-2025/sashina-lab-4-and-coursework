package ru.spb.itmo.pirsbd.asashina.validator;

import ru.spb.itmo.pirsbd.asashina.image.search.SearchRequest;

import java.util.ArrayList;
import java.util.List;

import static ru.spb.itmo.pirsbd.asashina.validator.ValidatorUtils.validateImage;

public class SearchRequestValidator {

    public static List<String> validate(SearchRequest request) {
        List<String> errors = new ArrayList<>();
        if (request.getImageData().isEmpty()) {
            errors.add("image_data must not be empty");
        }

        var limit = request.getMaxResults();
        if (limit <= 0) {
            errors.add("limit must be greater than 0");
        }

        var imageValidationResult = validateImage(request.getImageData());
        errors.addAll(imageValidationResult);
        return errors;
    }

}
