package pe.edu.upc.arquiwebgrupo02.dtos;

public class MensajeDTO {
    private String rol;
    private String texto;

    public MensajeDTO() {
    }

    public MensajeDTO(String rol, String texto) {
        this.rol = rol;
        this.texto = texto;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public String getTexto() {
        return texto;
    }

    public void setTexto(String texto) {
        this.texto = texto;
    }
}
