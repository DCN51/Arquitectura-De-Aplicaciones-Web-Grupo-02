package pe.edu.upc.arquiwebgrupo02.dtos;

public class SuscriptoresPorPlanDTO {

    private String nombrePlan;
    private Long cantidadSuscriptores;

    private boolean activo;

    public String getNombrePlan() {
        return nombrePlan;
    }

    public void setNombrePlan(String nombrePlan) {
        this.nombrePlan = nombrePlan;
    }

    public Long getCantidadSuscriptores() {
        return cantidadSuscriptores;
    }

    public void setCantidadSuscriptores(Long cantidadSuscriptores) {
        this.cantidadSuscriptores = cantidadSuscriptores;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

}
