package sptech.school.service;

import sptech.school.entity.Avaliacao;
import sptech.school.entity.Funcionario;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class AvaliacaoEmailTemplate {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final String FOOTER = "Mensagem automática do sistema de gestão do Rancho do Comanche. Em caso de dúvidas, fale com a gestão do restaurante.";

    public String assunto(int quantidade) {
        return quantidade == 1
                ? "Você recebeu uma avaliação no Rancho do Comanche"
                : "Você recebeu " + quantidade + " novas avaliações no Rancho do Comanche";
    }

    public Conteudo criar(Funcionario funcionario, List<Avaliacao> avaliacoes) {
        String nome = funcionario == null || funcionario.getNome() == null ? "profissional"
                : funcionario.getNome().trim();
        String primeiroNome = nome.isBlank() ? "profissional" : nome.split("\\s+")[0];
        double media = avaliacoes.stream().mapToInt(a -> a.getNota() == null ? 0 : a.getNota()).average().orElse(0);
        NumberFormat formatoMedia = NumberFormat.getNumberInstance(PT_BR);
        formatoMedia.setMinimumFractionDigits(1);
        formatoMedia.setMaximumFractionDigits(1);
        String mediaFormatada = formatoMedia.format(media);
        String quantidade = String.valueOf(avaliacoes.size());
        String intro = avaliacoes.size() == 1
                ? "Separamos o que a gestão escreveu sobre o seu trabalho."
                : "Separamos o que a gestão escreveu sobre o seu trabalho nos últimos dias.";
        String fechamento = media >= 4 ? "Continue com o ótimo trabalho!"
                : "Use esses comentários para evoluir ainda mais.";

        StringBuilder texto = new StringBuilder("AVALIAÇÕES DA EQUIPE\n\n")
                .append("Olá, ").append(primeiroNome).append("!\n\n").append(intro).append("\n\n")
                .append(quantidade).append(" avaliação").append(avaliacoes.size() == 1 ? "" : "ões")
                .append(" com comentário | Média das avaliações: ").append(mediaFormatada).append(" ★\n\n");
        StringBuilder html = new StringBuilder("""
                <!doctype html><html lang="pt-BR"><head><meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <meta name="color-scheme" content="light"><meta name="supported-color-schemes" content="light">
                </head><body style="margin:0;background:#f4f4f5;font-family:Arial,Helvetica,sans-serif;color:#334155;line-height:1.5">
                <div style="display:none;max-height:0;overflow:hidden">Veja o que a gestão escreveu sobre o seu trabalho.</div>
                <table role="presentation" width="100%" cellpadding="0" cellspacing="0" bgcolor="#f4f4f5" style="width:100%;background:#f4f4f5;padding:24px 12px">
                <tr><td align="center"><table role="presentation" cellpadding="0" cellspacing="0" width="100%" bgcolor="#ffffff"
                style="max-width:600px;width:100%;background:#fff;border:1px solid #e5e7eb;border-radius:12px;overflow:hidden">
                <tr><td bgcolor="#f04a00" style="background:#f04a00;padding:20px 24px;color:#fff">
                <table role="presentation" width="100%" cellpadding="0" cellspacing="0"><tr>
                <td width="60" valign="middle"><img src="cid:logo" width="48" height="48" alt="Rancho do Comanche" style="display:block;border:0"></td>
                <td valign="middle"><div style="font-size:22px;font-weight:bold">Rancho do Comanche</div>
                <div style="font-size:13px">Avaliações da equipe</div></td></tr></table></td></tr>
                <tr><td style="padding:28px 24px 12px"><div style="font-size:20px;font-weight:bold;color:#0f172a">Olá, """)
                .append(escape(primeiroNome)).append("!</div><p style=\"font-size:15px;margin:8px 0 20px\">")
                .append(escape(intro)).append("</p><table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\"><tr>")
                .append("<td bgcolor=\"#fff7ed\" style=\"background:#fff7ed;border-radius:8px;padding:12px;color:#7c2d12;font-size:14px\"><strong>")
                .append(quantidade).append(" avaliação").append(avaliacoes.size() == 1 ? "" : "ões")
                .append(" com comentário</strong></td><td width=\"12\"></td><td bgcolor=\"#fff7ed\" style=\"background:#fff7ed;border-radius:8px;padding:12px;color:#7c2d12;font-size:14px\"><strong>Média das avaliações: ")
                .append(mediaFormatada).append(" ★</strong></td></tr></table></td></tr>");
        for (Avaliacao avaliacao : avaliacoes) {
            int nota = Math.max(0, Math.min(5, avaliacao.getNota() == null ? 0 : avaliacao.getNota()));
            String estrelas = "★".repeat(nota) + "☆".repeat(5 - nota);
            String comentario = avaliacao.getDescricao() == null ? "" : avaliacao.getDescricao().trim();
            texto.append(estrelas).append(" (").append(nota).append(" de 5) — ")
                    .append(avaliacao.getCriadoEm() == null ? "" : DATA.format(avaliacao.getCriadoEm()))
                    .append("\n").append(comentario).append("\n\n----------------\n\n");
            html.append("<tr><td style=\"padding:0 24px 12px\"><table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"border:1px solid #e5e7eb;border-left:4px solid #f04a00;border-radius:12px\"><tr><td style=\"padding:16px\">")
                    .append("<table role=\"presentation\" width=\"100%\"><tr><td><span style=\"font-size:20px;color:#f59e0b\">")
                    .append("★".repeat(nota)).append("</span><span style=\"font-size:20px;color:#d1d5db\">")
                    .append("☆".repeat(5 - nota)).append("</span> <span style=\"font-size:13px;color:#6b7280\">")
                    .append(nota).append(" de 5</span></td><td align=\"right\" style=\"font-size:13px;color:#6b7280\">")
                    .append(avaliacao.getCriadoEm() == null ? "" : DATA.format(avaliacao.getCriadoEm()))
                    .append("</td></tr></table><div style=\"background:#fff7ed;border-radius:8px;padding:12px 14px;margin-top:12px;color:#1f2937;font-size:15px;word-break:break-word\">")
                    .append(escape(comentario).replace("\n", "<br>")).append("</div></td></tr></table></td></tr>");
        }
        texto.append(fechamento).append("\n\n").append(FOOTER);
        html.append("<tr><td style=\"padding:12px 24px 24px;font-size:15px;color:#334155\">").append(escape(fechamento))
                .append("</td></tr><tr><td bgcolor=\"#f8fafc\" style=\"background:#f8fafc;padding:18px 24px;color:#6b7280;font-size:13px\">")
                .append(escape(FOOTER)).append("</td></tr></table></td></tr></table></body></html>");
        return new Conteudo(texto.toString(), html.toString());
    }

    private String escape(String valor) {
        return valor.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    public record Conteudo(String texto, String html) {
    }
}
