# Boleto Rush! 2.3.16 — preparação de Play, sem publicação

## Binário e identidade

- Comercial: `br.com.proximaera.boletorush`, 2.3.16, versionCode 53, minSdk 26, alvo API 36. No Console, confirme o maior código já utilizado em todos os canais; se 53 tiver sido usado, incremente e gere novo AAB.
- QA: `br.com.proximaera.boletorush.qa` e `br.com.proximaera.boletorush.qa.v53`. Podem coexistir com o comercial, mas progresso e assinatura são separados. Não envie os APKs de QA ao Play.
- [CI QA aprovado](https://github.com/giulianocruz/boleto-rush-android/actions/runs/47884001732). O APK de QA tem bibliotecas ELF e ZIP alinhadas a 16 KB. Verificar também o AAB comercial. Não foi localizado AAB comercial 2.3.16; AABs históricos assinados de teste não são substitutos.

## Gate de assinatura e publicidade

1. Na ficha do app correto, obtenha a impressão **SHA-256 do certificado da chave de upload** do Console. Não confunda com a chave de assinatura usada pelo Google para os APKs distribuídos.
2. Use a chave já cadastrada no ambiente protegido do titular. Compare o certificado antes do build; não gere chave nova, não redefina e nunca envie segredo pelo chat ou GitHub público. Configure App ID e unidade recompensada próprios do Boleto Rush, confirmando a associação no AdMob. Nenhum ID demonstrativo pertence ao AAB comercial.
3. Gere em ambiente autorizado: `./gradlew :app:verifyPlayIdentity :app:verifyPlayConfiguration :app:bundleRelease`. As guardas existentes impedem release sem chave ou com IDs de demonstração.
4. Verifique a saída com JDK, Python 3.11+ e [bundletool oficial](https://developer.android.com/tools/bundletool):

```bash
export BOLETO_PLAY_UPLOAD_CERT_SHA256='<impressão pública no Play Console>'
export BOLETO_PLAY_MAX_VERSION_CODE='<maior código observado; 0 só no primeiro envio>'
bash scripts/verify_play_upload.sh app/build/outputs/bundle/release/app-release.aab /caminho/bundletool-all.jar
```

O verificador é somente leitura e não abre o arquivo da chave. Compara o certificado, assinatura JAR, versão, pacote, target, recursos AdMob e 16 KB. Se o código ou versão subir, configure `BOLETO_RELEASE_EXPECTED_VERSION_CODE` e `BOLETO_RELEASE_EXPECTED_VERSION`. A verificação local não substitui revisão do Play.

O workflow histórico usa `jarsigner -verify -strict`, que retornou código 4 no AAB de teste 1.6.0 porque o certificado era autoassinado e não encadeado a uma CA pública. A própria ferramenta reconheceu a assinatura criptográfica. Não substitua a chave por essa razão; valide com o certificado de upload oficial. O workflow histórico não foi alterado.

## Política, UMP e dados

| Cartão | Evidência / ponto a confirmar |
| --- | --- |
| Política de privacidade | HTML e Markdown nesta preparação refletem o fluxo atual, incluindo pré-carregamento e recompensas opcionais. Conferir que a URL pública mostra o texto aprovado antes de enviar. |
| Acesso e monetização | Sem cadastro, login, compras ou dinheiro real. Joga-se offline; anúncios e privacidade podem exigir rede. Declarar publicidade no candidato comercial que mantém AdMob. |
| Dados locais | Recordes, preferências e progresso são locais, sem envio próprio; limpar armazenamento ou desinstalar apaga os dados locais. Não confundir isso com coleta de SDK. |
| SDK Google Mobile Ads 25.5.0 | A documentação informa IP (localização aproximada possível), interações, diagnósticos e IDs de dispositivo/conta, para publicidade, análises e prevenção de fraude, com TLS. Conferir comportamentos e configurações efetivos para declarar coleta, compartilhamento, finalidade e opcionalidade. |
| ID de publicidade | O manifesto QA mesclado tem `com.google.android.gms.permission.AD_ID` e permissões AdServices; compare com o AAB comercial e preencha o cartão de ID de publicidade de acordo. |
| Consentimento (UMP) | Confirmar mensagens e regiões configuradas na conta, opções de privacidade acessíveis, recusa sem travar o jogo e crédito apenas ao concluir vídeo de teste. Não executar teste com anúncio comercial. |
| Conta Play | Preencher e-mail oficial, audiência real, IARC, imagens e Segurança dos dados. Para conta pessoal nova abrangida pela regra, são 12 testadores inscritos por 14 dias contínuos e nova autorização para produção. Ver a situação da conta. |

Fontes oficiais: [Play App Signing](https://support.google.com/googleplay/android-developer/answer/9842756), [API alvo](https://support.google.com/googleplay/android-developer/answer/11926878), [alinhamento de 16 KB](https://developer.android.com/guide/practices/page-sizes), [dados do SDK de anúncios](https://developers.google.com/admob/android/privacy/play-data-disclosure), [Segurança dos dados](https://support.google.com/googleplay/android-developer/answer/10787469), [UMP](https://developers.google.com/admob/android/privacy), [teste de contas pessoais](https://support.google.com/googleplay/android-developer/answer/14151465).
