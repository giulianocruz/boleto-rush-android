# Boleto Rush: Até o Fim do Mês

Frente separada do lançamento atual. Sem crossover com Brasil em Apuros.
O APK de teste do RPG usa br.com.proximaera.boletorush.qa.rpg (sem substituir o app ou os QAs atuais).

## Referência obrigatória antes de aprovar artes e telas

- Prancha 1: Boleto-Rush-01-Corrida-Salario-Casa.png (corrida, fechamento em forma de recibo, casa).
- Prancha 2: Boleto-Rush-02-Campanha-Carreira.png (calendário, carreira em crachás).
- HQ urbana brasileira adulta, traço forte, turquesa/coral/âmbar e protagonista de jaqueta ocre com bolsa. Priorizar leitura em tela pequena. Não integrar as pranchas como fundo pronto; separar as artes e manter texto e controles acessíveis.
- O layout atual de opções é uma bancada de mecânicas, não a versão gráfica aprovada.

## Primeiro checkpoint

Prévia isolada no menu do build de teste. Quatro semanas em que se escolhe a faixa, moedas de 5/10/25 centavos, cobranças e um boleto de R$ 12 com faixa segura. No fim, o salário cai uma vez; saldo negativo é permitido e a venda do ventilador é opcional. Contagem de semanas limpas é o primeiro ensaio de carreira, não uma promoção completa. Sem anúncios ou ligação com a economia existente. O save local e versionado guarda cada escolha confirmada e o fechamento inteiro, sem tocar no modo arcade. Volte à prévia pelo menu após fechar o app. Ainda não é o save completo de campanha nem a corrida em tempo real.

Build de QA: `BOLETO_RPG_QA=1 ./gradlew :app:verifyPlayIdentity :app:testDebugUnitTest :app:assembleDebug`.

## Prévia experimental da corrida

Abra a Feira e toque em **TESTAR CORRIDA EM TEMPO REAL**. Arraste horizontalmente ou toque na pista para trocar de faixa; os botões de faixa oferecem o mesmo controle. As opções chegam à linha de chegada em tempo real e cada travessia confirmada entra no mesmo save local. Os chefões têm alerta e janela maior. Use **PAUSAR CORRIDA** ou leve o app ao fundo para congelar o relógio. Se fechar definitivamente, retome pelo último evento gravado, não pelo último quadro de animação. A opção sem tempo continua acessível. O protótipo ainda usa geometria simples, sem substituir a arte original e sem alterar o modo arcade.

## Critério para homologar o save no Android

Instale o APK QA limpo; escolha Direita no primeiro evento e confirme Troco do pastel com R$ 7,25. Use force-stop, reabra e entre na prévia: posição e saldo devem voltar. Conclua a quarta semana, anote o saldo, faça force-stop e reabra mais uma vez: o salário não pode cair outra vez. Compre o ventilador e repita para conferir saldo e propriedade. Confirme que o save do modo atual não foi modificado.

## Caminho até o jogo completo

1. Feira Noturna em tempo real com o controle do corredor atual, chefe telegrafado, HUD enxuto, fechamento em recibo e save separado. Comparar as capturas às pranchas antes de distribuir. Verificar retomada, compra e venda sem duplicar salário.
2. Terminal e Centro: quatro semanas e um chefe por mês. Rotas arriscadas, promoções, casa visível e recuperação de dívida sem anúncio nem venda obrigatória. Epílogo no terceiro salário.
3. Teste da campanha de ponta a ponta, de preferência também em aparelho real. Medir tempo até primeira compra possível (8–12 min), tempo de campanha na primeira vez (35–60 min), duração da recuperação após um boleto forte e casos sem saída. São metas de teste, não resultados atuais. Ranking fica fora desta entrega.
4. Registre horas reais da Feira e recalcule o prazo dos outros capítulos. 25 de janeiro de 2027 era uma meta condicional de pacote pronto para envio, não data de aprovação.


## Critério de edição visual (teste de Giuliano, 07/12)

- No RPG, a primeira tela não pode ser a home do Clássico; mostre Começar/Continuar e Opções. Campanha, Casa e Carreira só entram no menu quando tiverem função. Modo sem tempo fica em Opções e continua acessível.
- Na pista, o permanente é semana, saldo, pausa e controles utilizáveis. Não empilhe texto de objetivo, combo, tutorial, faixa atual e aviso de chefão. Use destaque no próprio espaço da pista e texto de alerta curto. No Clássico, as observações do jogador sobre Cofre, placar e sobreposição do chefão ficam registradas, mas esta branch não altera a edição atual.
- O resultado mostra salário, saldo e a próxima decisão; estatísticas extras ficam em detalhes quando existirem. Azul-petróleo funciona como base quieta; a identidade vem das pranchas em HQ, dos personagens e dos acentos, não de mais cromos ou letreiros.
- Trilha leve que possa ficar em segundo plano; sons distintos para moeda, boleto e salário, sem cobrir o aviso do chefão e com opção de silenciar quando a trilha for integrada. As artes e áudio finais ainda não estão incorporados nesta triagem de interface.
