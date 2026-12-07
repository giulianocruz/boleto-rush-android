# Boleto Rush: Até o Fim do Mês

Frente separada do lançamento atual. Sem crossover com Brasil em Apuros.
O APK de teste do RPG usa br.com.proximaera.boletorush.qa.rpg (sem substituir o app ou os QAs atuais).

## Referência obrigatória antes de aprovar artes e telas

- Prancha 1: Boleto-Rush-01-Corrida-Salario-Casa.png (corrida, fechamento em forma de recibo, casa).
- Prancha 2: Boleto-Rush-02-Campanha-Carreira.png (calendário, carreira em crachás).
- HQ urbana brasileira adulta, traço forte, turquesa/coral/âmbar e protagonista de jaqueta ocre com bolsa. Priorizar leitura em tela pequena. Não integrar as pranchas como fundo pronto; separar as artes e manter texto e controles acessíveis.
- O layout atual de opções é uma bancada de mecânicas, não a versão gráfica aprovada.

## Primeiro checkpoint

Prévia isolada no menu do build de teste. Quatro semanas em que se escolhe a faixa, moedas de 5/10/25 centavos, cobranças e um boleto de R$ 12 com faixa segura. No fim, o salário cai uma vez; saldo negativo é permitido e a venda do ventilador é opcional. Contagem de semanas limpas é o primeiro ensaio de carreira, não uma promoção completa. Sem anúncios ou ligação com a economia existente. Estado sobrevivente à recriação normal de configuração da tela, não um save durável de campanha.

Build de QA: `BOLETO_RPG_QA=1 ./gradlew :app:verifyPlayIdentity :app:testDebugUnitTest :app:assembleDebug`.

## Caminho até o jogo completo

1. Feira Noturna em tempo real com o controle do corredor atual, chefe telegrafado, HUD enxuto, fechamento em recibo e save separado. Comparar as capturas às pranchas antes de distribuir. Verificar retomada, compra e venda sem duplicar salário.
2. Terminal e Centro: quatro semanas e um chefe por mês. Rotas arriscadas, promoções, casa visível e recuperação de dívida sem anúncio nem venda obrigatória. Epílogo no terceiro salário.
3. Teste da campanha de ponta a ponta, de preferência também em aparelho real. Medir tempo até primeira compra possível (8–12 min), tempo de campanha na primeira vez (35–60 min), duração da recuperação após um boleto forte e casos sem saída. São metas de teste, não resultados atuais. Ranking fica fora desta entrega.
4. Registre horas reais da Feira e recalcule o prazo dos outros capítulos. 25 de janeiro de 2027 era uma meta condicional de pacote pronto para envio, não data de aprovação.
