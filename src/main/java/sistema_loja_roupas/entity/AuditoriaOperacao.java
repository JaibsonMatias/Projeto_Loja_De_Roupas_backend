package sistema_loja_roupas.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "auditoria_operacoes")
public class AuditoriaOperacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String usuario;

    @Column(nullable = false, length = 10)
    private String metodo;

    @Column(nullable = false, length = 255)
    private String recurso;

    @Column(name = "status_http", nullable = false)
    private Integer statusHttp;

    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora;

    protected AuditoriaOperacao() {
    }

    public AuditoriaOperacao(
            String usuario,
            String metodo,
            String recurso,
            Integer statusHttp) {
        this.usuario = usuario;
        this.metodo = metodo;
        this.recurso = recurso;
        this.statusHttp = statusHttp;
        this.dataHora = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getUsuario() {
        return usuario;
    }

    public String getMetodo() {
        return metodo;
    }

    public String getRecurso() {
        return recurso;
    }

    public Integer getStatusHttp() {
        return statusHttp;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }
}
