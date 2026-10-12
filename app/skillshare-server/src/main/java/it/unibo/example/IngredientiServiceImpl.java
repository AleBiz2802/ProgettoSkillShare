package it.unibo.example;

import com.google.gwt.user.server.rpc.jakarta.RemoteServiceServlet;

/** Server side implementation of the RPC service.
 */
public class IngredientiServiceImpl extends RemoteServiceServlet implements
        IngredientiService {

        @Override
        public Boolean aggiungiIngrediente(String ingrediente, Integer grammi) throws IllegalArgumentException {
            //System.out.println("Aggiungendo un ingrediente...");
            // Aggiungere eventuali controlli sugli input

            return DatabaseIngredientiExample.aggiungiIngrediente(ingrediente, grammi);
        }

        @Override
        public IngredientiResponse prendiIngredienti() throws IllegalArgumentException {

            IngredientiResponse response = new IngredientiResponse();
            response.ingredienti = DatabaseIngredientiExample.listaIngredienti();
            response.grammi = DatabaseIngredientiExample.listaGrammi();
            response.status = 200; // Status 200 : OK


            return response;
        }
    
}
