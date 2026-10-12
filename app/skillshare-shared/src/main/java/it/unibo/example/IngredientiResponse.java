package it.unibo.example;

import java.io.Serializable;
import java.util.List;

public class IngredientiResponse implements Serializable{

    public List<String> ingredienti;
    public List<Integer> grammi;
    public Integer status;
}
