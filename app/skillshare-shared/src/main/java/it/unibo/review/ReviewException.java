package it.unibo.review;

import it.unibo.error.MultipleErrorException;

import java.util.ArrayList;
import java.util.List;

/**
 * Eccezione relativa al rifiuto di una recensione.
 * Contiene l'elenco degli errori riscontrati.
 */
public class ReviewException extends MultipleErrorException {

    private ArrayList<ReviewError> errors = new ArrayList<>();

    @SuppressWarnings("unused")
    private ReviewException() {}

    public ReviewException(List<ReviewError> errors) {
        super(errors);
        this.errors = new ArrayList<>(errors);
    }

    @Override
    public List<ReviewError> getErrors() {
        return errors;
    }
}