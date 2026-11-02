package it.unibo.skill;

/**
 * Eccezione lanciata quando il server rifiuta
 * un tag perchè non rispetta i requisiti richiesti.
 */

public class TagException extends Exception {

    private TagError error;

    @SuppressWarnings("unsued")
    private TagException() {}

    public TagException(TagError error) {
        super(error.getMessage());
        this.error = error;
    }

    public TagError getError() {
        return error;
    }


}
