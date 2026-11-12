# Configuração de e-mail

No Gmail, ative a verificação em duas etapas e crie uma **senha de app**.

Defina estas variáveis na configuração de execução do IntelliJ (nunca no repositório):

- `MAIL_USERNAME`
- `MAIL_PASSWORD`
- `AVALIACAO_EMAIL_ENABLED=true`

O Gmail tem limite aproximado de 500 e-mails por dia. O backend precisa
estar em execução para processar os envios; se estiver desligado, o próximo
início faz a recuperação dentro da janela configurada.

Os primeiros e-mails podem cair na caixa de spam.

Para testar avaliações do dia, use `AVALIACAO_EMAIL_TESTE=true` e faça
`POST /avaliacao/email/processar-pendentes` (não precisa de body). Desative essa opção depois do teste.
