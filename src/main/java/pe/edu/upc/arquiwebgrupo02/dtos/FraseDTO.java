package pe.edu.upc.arquiwebgrupo02.dtos;

public class FraseDTO {
    private String texto;
    private String autor;

    public FraseDTO() {
    }

    public FraseDTO(String texto, String autor) {
        this.texto = texto;
        this.autor = autor;
    }

    public String getTexto() {
        return texto;
    }

    public void setTexto(String texto) {
        this.texto = texto;
    }

    public String getAutor() {
        return autor;
    }

    public void setAutor(String autor) {
        this.autor = autor;
    }
}
