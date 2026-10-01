import '../core/api/api_client.dart';
import '../core/auth/auth_repository.dart';
import '../core/auth/google_sign_in_service.dart';
import '../core/auth/token_storage.dart';
import '../features/catalog/data/catalog_repository.dart';
import '../features/catalog/domain/lesson_summary.dart';
import '../features/catalog/domain/subject.dart';
import '../features/catalog/domain/track.dart';
import '../features/catalog/domain/track_detail.dart';
import '../features/catalog/domain/track_progress.dart';
import '../features/lesson/data/lesson_position_repository.dart';
import '../features/lesson/data/lesson_repository.dart';
import '../features/lesson/domain/answer_result.dart';
import '../features/lesson/domain/exercise.dart';
import '../features/lesson/domain/exercise_option.dart';
import '../features/lesson/domain/full_lesson.dart';
import '../features/lesson/domain/lesson_block.dart';
import '../features/lesson/domain/lesson_position.dart';
import '../features/lesson/domain/media_ref.dart';
import '../features/profile/data/profile_repository.dart';
import '../features/profile/domain/user_profile.dart';
import '../features/progress/data/progress_repository.dart';
import '../features/progress/domain/streak.dart';

const String _quimicaSubjectId = 'quimica';
const String _matematicaSubjectId = 'matematica';
const String _fisicaSubjectId = 'fisica';
const String _biologiaSubjectId = 'biologia';
const String _quimicaBaseTrackId = 'quimica-base';
const String _quimicaEnemTrackId = 'quimica-enem';
const String _matematicaBaseTrackId = 'matematica-base';
const String _matematicaGeoTrackId = 'matematica-geometria';
const String _fisicaBaseTrackId = 'fisica-base';
const String _biologiaBaseTrackId = 'biologia-base';
const String _aula1LessonId = 'aula-1-fundamentos';
const int _quimicaBaseCompleted = 3;
const int _quimicaBaseTotal = 8;
const int _quimicaEnemTotal = 12;
const int _defaultTrackTotal = 8;

const String _exUfmgId = 'ex-ufmg';
const String _exUelId = 'ex-uel';
const String _exEnem2020Id = 'ex-enem-2020';
const String _exEnem2019Id = 'ex-enem-2019';
const String _exVunespId = 'ex-vunesp';
const String _exFuvestId = 'ex-fuvest';
const String _exUnitinsId = 'ex-unitins';

const String _estadosMediaKey = 'media/demo-estados-fisicos.svg';
const String _atomoMediaKey = 'media/demo-estrutura-atomo.svg';

final Map<String, MediaRef> _aula1Media = <String, MediaRef>{
  _estadosMediaKey: const MediaRef(
    key: _estadosMediaKey,
    url:
        'https://upload.wikimedia.org/wikipedia/commons/0/04/States_of_matter_EN.svg',
    contentType: 'image/svg+xml',
    altText: 'Os três estados físicos da matéria: sólido, líquido e gasoso.',
    width: 480,
    height: 320,
  ),
  _atomoMediaKey: const MediaRef(
    key: _atomoMediaKey,
    url:
        'https://upload.wikimedia.org/wikipedia/commons/2/2b/Stylised_atom_with_three_Bohr_model_orbits_and_stylised_nucleus.svg',
    contentType: 'image/svg+xml',
    altText: 'Estrutura do átomo: núcleo com prótons e nêutrons e eletrosfera.',
    width: 400,
    height: 400,
  ),
};

class _NoopGoogleSignInService implements GoogleSignInService {
  const _NoopGoogleSignInService();

  @override
  Future<GoogleIdentity?> signIn() async => null;
}

class FakeAuthRepository extends AuthRepository {
  FakeAuthRepository({required this.tokenStorage})
      : super(
          apiClient: ApiClient(),
          tokenStorage: tokenStorage,
          googleSignInService: const _NoopGoogleSignInService(),
        );

  final TokenStorage tokenStorage;

  @override
  Future<void> devSignIn() async {
    await tokenStorage.write(
      access: 'demo-access-token',
      refresh: 'demo-refresh-token',
    );
  }

  @override
  Future<String> refresh() async => 'demo-access-token';

  @override
  Future<void> signOut() async {
    await tokenStorage.clear();
  }

  @override
  Future<bool> signInWithGoogle() async {
    await tokenStorage.write(
      access: 'demo-access-token',
      refresh: 'demo-refresh-token',
    );
    return true;
  }
}

class FakeCatalogRepository extends CatalogRepository {
  FakeCatalogRepository() : super(apiClient: ApiClient());

  @override
  Future<List<Subject>> fetchSubjects() async {
    return const <Subject>[
      Subject(
        id: _quimicaSubjectId,
        name: 'Química',
        description: 'Fundamentos da Química para o vestibular e o ENEM',
      ),
      Subject(
        id: _matematicaSubjectId,
        name: 'Matemática',
        description: 'Funções, geometria e álgebra do ENEM',
      ),
      Subject(
        id: _fisicaSubjectId,
        name: 'Física',
        description: 'Mecânica, ondas e eletricidade',
      ),
      Subject(
        id: _biologiaSubjectId,
        name: 'Biologia',
      ),
    ];
  }

  @override
  Future<List<Track>> fetchTracks(String subjectId) async {
    switch (subjectId) {
      case _quimicaSubjectId:
        return const <Track>[
          Track(
            id: _quimicaBaseTrackId,
            title: 'Química — base',
            description: 'A trilha inicial de Química, da matéria aos átomos',
          ),
          Track(
            id: _quimicaEnemTrackId,
            title: 'Química — ENEM',
            description: 'Foco nas questões e temas mais cobrados na prova',
          ),
        ];
      case _matematicaSubjectId:
        return const <Track>[
          Track(
            id: _matematicaBaseTrackId,
            title: 'Matemática — base',
            description: 'Funções, álgebra e raciocínio numérico',
          ),
          Track(
            id: _matematicaGeoTrackId,
            title: 'Matemática — geometria',
            description: 'Plana, espacial e analítica',
          ),
        ];
      case _fisicaSubjectId:
        return const <Track>[
          Track(
            id: _fisicaBaseTrackId,
            title: 'Física — base',
            description: 'Mecânica, ondas e eletricidade',
          ),
        ];
      case _biologiaSubjectId:
        return const <Track>[
          Track(
            id: _biologiaBaseTrackId,
            title: 'Biologia — base',
            description: 'Células, genética e ecologia',
          ),
        ];
      default:
        return const <Track>[];
    }
  }

  @override
  Future<TrackDetail> fetchTrackDetail(String trackId) async {
    return const TrackDetail(
      id: _quimicaBaseTrackId,
      title: 'Química — base',
      description: 'A trilha inicial de Química, da matéria aos átomos',
      lessons: <LessonSummary>[
        LessonSummary(
          id: _aula1LessonId,
          title: 'Aula 1 — Fundamentos da Química',
          description: 'Matéria, substâncias, misturas, separação e átomos.',
          exerciseCount: 7,
          estimatedMinutes: 10,
        ),
        LessonSummary(id: 'aula-2', title: 'Aula 2 · Modelos atômicos'),
        LessonSummary(id: 'aula-3', title: 'Aula 3 · Tabela periódica'),
        LessonSummary(
          id: 'aula-4',
          title: 'Aula 4 · Ligações químicas',
          description:
              'Iônica, covalente e metálica — entenda como e por que os '
              'átomos se unem.',
          exerciseCount: 5,
          estimatedMinutes: 8,
        ),
        LessonSummary(id: 'aula-5', title: 'Aula 5 · Funções inorgânicas'),
        LessonSummary(id: 'aula-6', title: 'Aula 6 · Reações químicas'),
        LessonSummary(id: 'aula-7', title: 'Aula 7 · Estequiometria'),
        LessonSummary(id: 'aula-8', title: 'Aula 8 · Soluções'),
      ],
    );
  }

  @override
  Future<TrackProgress> fetchTrackProgress(String trackId) async {
    switch (trackId) {
      case _quimicaBaseTrackId:
        return const TrackProgress(
          completedLessons: _quimicaBaseCompleted,
          totalLessons: _quimicaBaseTotal,
          lessonPercents: <String, int>{},
        );
      case _quimicaEnemTrackId:
        return const TrackProgress(
          completedLessons: 0,
          totalLessons: _quimicaEnemTotal,
          lessonPercents: <String, int>{},
        );
      default:
        return const TrackProgress(
          completedLessons: 0,
          totalLessons: _defaultTrackTotal,
          lessonPercents: <String, int>{},
        );
    }
  }
}

class FakeLessonRepository extends LessonRepository {
  FakeLessonRepository() : super(apiClient: ApiClient());

  @override
  Future<FullLesson> fetchLesson(String id) async {
    if (id == _aula1LessonId) {
      return _aula1Lesson;
    }
    return FullLesson(
      id: id,
      title: 'Em breve',
      blocks: const <LessonBlock>[
        ContentBlock(id: 'em-breve-0', contentMarkdown: 'Conteúdo em breve.'),
      ],
    );
  }

  @override
  Future<AnswerResult> submitAnswer(
    String exerciseId, {
    String? optionId,
    String? answer,
  }) async {
    final _DemoExercise? exercise = _demoExercises[exerciseId];
    if (exercise == null) {
      return const AnswerResult(correct: false);
    }
    final _DemoOption? option =
        optionId == null ? null : exercise.optionsById[optionId];
    if (option == null) {
      return AnswerResult(
        correct: false,
        explanation: exercise.explanation,
      );
    }
    return AnswerResult(
      correct: option.correct,
      feedback: option.feedback,
      explanation: exercise.explanation,
    );
  }

  @override
  Future<void> completeLesson(String id) async {}
}

class FakeLessonPositionRepository extends LessonPositionRepository {
  FakeLessonPositionRepository() : super(apiClient: ApiClient());

  @override
  Future<LessonPosition> fetchPosition(String lessonId) async {
    return const LessonPosition.notStarted();
  }

  @override
  Future<void> reportReached(String lessonId, String blockId) async {}
}

class FakeProgressRepository extends ProgressRepository {
  FakeProgressRepository() : super(apiClient: ApiClient());

  @override
  Future<Streak?> fetchStreak() async {
    return Streak(
      currentStreak: 4,
      longestStreak: 9,
      lastActivityDate: DateTime.now(),
    );
  }
}

class FakeProfileRepository extends ProfileRepository {
  FakeProfileRepository() : super(apiClient: ApiClient());

  static const UserProfile _demoProfile = UserProfile(
    name: 'Ana',
    email: 'ana.souza@gmail.com',
  );

  @override
  Future<UserProfile> fetchMe() async {
    return _demoProfile;
  }

  @override
  Future<UserProfile> updateName(String name) async {
    return UserProfile(name: name, email: _demoProfile.email);
  }
}

class _DemoOption {
  const _DemoOption({
    required this.id,
    required this.text,
    required this.correct,
    this.feedback,
  });

  final String id;
  final String text;
  final bool correct;
  final String? feedback;

  ExerciseOption toExerciseOption() => ExerciseOption(id: id, text: text);
}

class _DemoExercise {
  _DemoExercise({
    required this.id,
    required this.prompt,
    required this.explanation,
    required this.options,
  }) : optionsById = <String, _DemoOption>{
          for (final _DemoOption option in options) option.id: option,
        };

  final String id;
  final String prompt;
  final String explanation;
  final List<_DemoOption> options;
  final Map<String, _DemoOption> optionsById;

  ExerciseBlock toExerciseBlock() {
    return ExerciseBlock(
      id: id,
      exercise: Exercise(
        id: id,
        type: ExerciseType.multipleChoice,
        prompt: prompt,
        options: options
            .map((_DemoOption option) => option.toExerciseOption())
            .toList(growable: false),
      ),
    );
  }
}

List<_DemoOption> _options(
  String exerciseId,
  List<(String, bool, String?)> raw,
) {
  const List<String> letters = <String>['a', 'b', 'c', 'd', 'e'];
  return <_DemoOption>[
    for (int index = 0; index < raw.length; index++)
      _DemoOption(
        id: '$exerciseId-${letters[index]}',
        text: raw[index].$1,
        correct: raw[index].$2,
        feedback: raw[index].$3,
      ),
  ];
}

final _DemoExercise _exUfmg = _DemoExercise(
  id: _exUfmgId,
  prompt:
      'Embora uma substância pura, como a água destilada, e uma mistura homogênea, como a água mineral, possam apresentar aspecto uniforme, a substância pura difere da mistura homogênea por:',
  explanation:
      'Uma **substância pura** tem **constantes físicas definidas**: ponto de fusão e de ebulição fixos. Uma **mistura homogênea** funde e ferve em *faixas* de temperatura. Por isso a resposta é a **(C)** — é a constância das propriedades físicas que distingue a substância pura, não a aparência.',
  options: _options(_exUfmgId, <(String, bool, String?)>[
    (
      'ser visualmente mais límpida.',
      false,
      'Limpidez é aparência — as duas podem ser uniformes e límpidas. Não é isso que as distingue.',
    ),
    (
      'apresentar maior afinidade química.',
      false,
      '"Afinidade química" não é a propriedade que separa substância pura de mistura.',
    ),
    ('apresentar constantes físicas definidas.', true, null),
    (
      'apresentar maior interação entre as moléculas.',
      false,
      'A intensidade das interações não é o critério — o que distingue são as constantes físicas.',
    ),
  ]),
);

final _DemoExercise _exUel = _DemoExercise(
  id: _exUelId,
  prompt:
      'Um rapaz pediu sua namorada em casamento, presenteando-a com uma aliança de ouro 18 quilates. Para comemorar, brindaram com água gaseificada com gelo, ao ar livre.\n\nOs sistemas **ouro 18 quilates**, **água gaseificada com gelo** e **ar atmosférico** são, respectivamente:',
  explanation:
      '**Ouro 18 quilates** é uma *liga metálica* → mistura **homogênea**. **Água gaseificada com gelo** tem várias fases (gelo sólido, água líquida, gás) → mistura **heterogênea**. O **ar atmosférico** é uma mistura **homogênea** de gases. Logo: homogênea, heterogênea, homogênea — alternativa **(D)**.',
  options: _options(_exUelId, <(String, bool, String?)>[
    (
      'substância heterogênea, mistura heterogênea e mistura homogênea.',
      false,
      null,
    ),
    (
      'mistura heterogênea, mistura homogênea e substância homogênea.',
      false,
      null,
    ),
    (
      'substância homogênea, mistura heterogênea e mistura homogênea.',
      false,
      'Ouro 18 quilates não é substância — é uma liga, ou seja, uma mistura.',
    ),
    (
      'mistura homogênea, mistura heterogênea e mistura homogênea.',
      true,
      null,
    ),
    (
      'mistura heterogênea, substância homogênea e substância heterogênea.',
      false,
      null,
    ),
  ]),
);

final _DemoExercise _exEnem2020 = _DemoExercise(
  id: _exEnem2020Id,
  prompt:
      'As pilhas zinco-carbono têm um invólucro externo de aço (liga de ferro-carbono), um ânodo de zinco, um cátodo de grafita e um eletrólito em pasta. Na reciclagem, após a moagem, uma etapa separa o aço do invólucro dos demais componentes.\n\nQue processo aplicado à pilha moída permite obter essa separação?',
  explanation:
      'O **aço** é uma liga de **ferro**, material ferromagnético. Um **eletroímã** atrai e separa o invólucro de aço dos demais componentes (zinco e grafita), que não são magnéticos. Resposta **(B)**.',
  options: _options(_exEnem2020Id, <(String, bool, String?)>[
    ('Catação manual', false, null),
    ('Ação de um eletroímã', true, null),
    ('Flotação', false, null),
    ('Dissolução em ácido', false, null),
    (
      'Centrifugação',
      false,
      'A centrifugação separa por densidade, não por magnetismo — não isola seletivamente o aço.',
    ),
  ]),
);

final _DemoExercise _exEnem2019 = _DemoExercise(
  id: _exEnem2019Id,
  prompt:
      'Sistemas de dessalinização da água do mar usam duas câmaras — uma com água doce e outra com água salgada — separadas por uma membrana semipermeável. Aplicando-se pressão na câmara com água salgada, a água pura é forçada a passar pela membrana para a câmara de água doce.\n\nO processo descrito para a purificação da água é denominado:',
  explanation:
      'Aplicar **pressão** na água salgada para forçar a água pura através de uma **membrana semipermeável**, retendo os sais, é exatamente a **osmose reversa**. Resposta **(E)**.',
  options: _options(_exEnem2019Id, <(String, bool, String?)>[
    (
      'filtração.',
      false,
      'Filtração retém sólidos em suspensão — não separa sais dissolvidos.',
    ),
    ('adsorção.', false, null),
    (
      'destilação.',
      false,
      'A destilação envolve mudança de estado por aquecimento — aqui não há aquecimento, e sim pressão.',
    ),
    ('troca iônica.', false, null),
    ('osmose reversa.', true, null),
  ]),
);

final _DemoExercise _exVunesp = _DemoExercise(
  id: _exVunespId,
  prompt:
      'Na preparação do café, a água quente entra em contato com o pó e é separada no coador.\n\nAs operações envolvidas nessa separação são, respectivamente:',
  explanation:
      'A água quente **extrai** as substâncias solúveis do pó (extração) e, em seguida, o coador **retém** o pó insolúvel deixando o líquido passar (filtração). Resposta **(D)**.',
  options: _options(_exVunespId, <(String, bool, String?)>[
    ('destilação e decantação.', false, null),
    ('filtração e destilação.', false, null),
    ('destilação e coação.', false, null),
    ('extração e filtração.', true, null),
    (
      'extração e decantação.',
      false,
      'A segunda etapa é o coador retendo o pó — isso é filtração, não decantação.',
    ),
  ]),
);

final _DemoExercise _exFuvest = _DemoExercise(
  id: _exFuvestId,
  prompt:
      'O átomo constituído de 17 prótons, 18 nêutrons e 17 elétrons possui número atômico e número de massa iguais a:',
  explanation:
      '**Z** = número de prótons = **17**. **A** = prótons + nêutrons = 17 + 18 = **35** (os elétrons não entram no número de massa). Resposta **(C)**.',
  options: _options(_exFuvestId, <(String, bool, String?)>[
    (
      'Z = 17 e A = 17',
      false,
      'A é a soma de prótons + nêutrons, não apenas os prótons.',
    ),
    (
      'Z = 18 e A = 35',
      false,
      'Z é o nº de prótons (17), não de nêutrons.',
    ),
    ('Z = 17 e A = 35', true, null),
    ('Z = 35 e A = 17', false, null),
    ('Z = 18 e A = 17', false, null),
  ]),
);

final _DemoExercise _exUnitins = _DemoExercise(
  id: _exUnitinsId,
  prompt:
      'Com relação à classificação periódica moderna dos elementos, identifique a afirmação verdadeira:',
  explanation:
      'Elementos de uma mesma **família** (coluna) têm o mesmo número de elétrons na **camada de valência** — por isso têm propriedades químicas semelhantes. Resposta **(A)**.',
  options: _options(_exUnitinsId, <(String, bool, String?)>[
    (
      'Em uma família, os elementos apresentam geralmente o mesmo número de elétrons na última camada.',
      true,
      null,
    ),
    (
      'Na tabela periódica, os elementos estão em ordem decrescente de massas atômicas.',
      false,
      'A ordem é crescente de número atômico (Z), não decrescente de massa.',
    ),
    (
      'Em uma família, os elementos apresentam propriedades químicas bem distintas.',
      false,
      'É o contrário: a mesma família tem propriedades semelhantes.',
    ),
    (
      'Em um período, os elementos apresentam propriedades químicas semelhantes.',
      false,
      'Propriedades semelhantes ocorrem na mesma família (coluna), não no mesmo período (linha).',
    ),
    (
      'Todos os elementos representativos pertencem ao grupo B da tabela periódica.',
      false,
      null,
    ),
  ]),
);

final Map<String, _DemoExercise> _demoExercises = <String, _DemoExercise>{
  for (final _DemoExercise exercise in <_DemoExercise>[
    _exUfmg,
    _exUel,
    _exEnem2020,
    _exEnem2019,
    _exVunesp,
    _exFuvest,
    _exUnitins,
  ])
    exercise.id: exercise,
};

final FullLesson _aula1Lesson = FullLesson(
  id: _aula1LessonId,
  title: 'Aula 1 — Fundamentos da Química',
  description: 'Matéria, substâncias, misturas, separação e átomos.',
  tags: const <String>[
    'Química geral',
    'Substâncias e misturas',
    'Estrutura atômica',
    'ENEM',
  ],
  media: _aula1Media,
  summary: const <String>[
    'Matéria tem massa e ocupa espaço, e existe em três estados físicos.',
    'Substâncias puras (simples e compostas) se distinguem das misturas '
        '(homogêneas e heterogêneas).',
    'Cada técnica de separação explora uma propriedade diferente dos '
        'componentes.',
    'O átomo tem prótons, nêutrons e elétrons — e Z e A vêm dessas contagens.',
  ],
  blocks: <LessonBlock>[
    ContentBlock(id: 'aula1-c0', contentMarkdown: r'''## Para começar

**Água pura e água potável são a mesma coisa?**

**Água pura** é somente H₂O — nenhuma outra substância presente. É difícil de encontrar na natureza; em laboratório, chamamos de *água destilada*.

**Água potável** é uma *mistura*: H₂O com sais minerais, cloro e outras substâncias em quantidades controladas. É própria para consumo, mas **não é pura**.

Essa distinção — **substância pura** versus **mistura** — é o tema central desta aula.
'''),
    ContentBlock(id: 'aula1-c1', contentMarkdown: r'''## Matéria

**Matéria é tudo que tem massa e ocupa espaço.** Qualquer coisa que você possa tocar, pesar ou medir. Luz e calor não são matéria — não têm massa.

Os três estados físicos:

- **Sólido** — forma e volume fixos; partículas bem juntas. *Ex.: gelo, ferro, sal.*
- **Líquido** — volume fixo, mas assume a forma do recipiente; partículas próximas, com liberdade de movimento. *Ex.: água, óleo, álcool.*
- **Gasoso** — nem forma nem volume fixos; partículas separadas e em movimento rápido. *Ex.: vapor d'água, CO₂, ar.*

![Os três estados físicos da matéria](mate-media:media/demo-estados-fisicos.svg)

A água é o único exemplo cotidiano que existe nos três estados — por isso aparece muito no ENEM.
'''),
    ContentBlock(id: 'aula1-c2', contentMarkdown: r'''## Substâncias e misturas

Toda matéria é feita de substâncias. A questão é: **quantas, e como estão combinadas?**

**Substância pura** — composição fixa e propriedades definidas, sempre as mesmas.

- **Simples:** um único elemento. *Ex.: ouro (Au), oxigênio (O₂).*
- **Composta:** dois ou mais elementos unidos. *Ex.: água (H₂O), sal de cozinha (NaCl).*

**Mistura** — duas ou mais substâncias juntas, sem proporção fixa.

- **Homogênea:** aparência uniforme, não dá para ver os componentes. *Ex.: água com sal dissolvido, ar, vinagre.*
- **Heterogênea:** dá para distinguir os componentes. *Ex.: água com óleo, areia na água.*

**Atenção:** água pura (H₂O) é substância pura. Água da torneira é mistura.
'''),
    _exUfmg.toExerciseBlock(),
    _exUel.toExerciseBlock(),
    ContentBlock(id: 'aula1-c3', contentMarkdown: r'''## Separação de misturas

Se uma mistura pode ser separada, cada técnica explora uma **propriedade diferente** dos componentes.

- **Filtração** — uma barreira (filtro) retém o sólido e deixa o líquido passar. *Ex.: café coado, tratamento de esgoto.*
- **Decantação** — aproveita a diferença de **densidade**: o mais denso afunda ou se separa. *Ex.: óleo sobre água, areia que assenta.*
- **Destilação** — aquece até o componente mais **volátil** virar vapor, depois condensa. *Ex.: água pura a partir do mar, refino do petróleo.*
- **Evaporação** — elimina o solvente líquido por aquecimento, recuperando o soluto sólido. *Ex.: sal extraído da água do mar nas salinas.*
'''),
    ContentBlock(id: 'aula1-c4', contentMarkdown: r'''## Outros métodos de separação

Aparecem em contextos específicos — sobretudo em questões ambientais e de saúde.

- **Osmose reversa** — aplica **pressão** para forçar a água por uma membrana semipermeável, retendo sais e impurezas *dissolvidas* (não só sólidos em suspensão). *Ex.: dessalinização, purificadores domésticos.*
- **Centrifugação** — usa a força centrífuga para separar componentes de densidades diferentes. *Ex.: hemograma, separação do leite.*
- **Cromatografia** — separa pela diferença de **afinidade** com um solvente; cada componente caminha a uma velocidade. *Ex.: análise forense, controle de doping.*
'''),
    _exEnem2020.toExerciseBlock(),
    _exEnem2019.toExerciseBlock(),
    _exVunesp.toExerciseBlock(),
    ContentBlock(id: 'aula1-c5', contentMarkdown: r'''## Átomos e tabela periódica

As substâncias são feitas de **átomos**. Cada elemento tem um tipo único de átomo — e a tabela periódica é o mapa desses elementos.

**Dentro do átomo:**

| Partícula | Carga | Fica no |
|---|---|---|
| Próton (p⁺) | + | núcleo |
| Nêutron (n⁰) | 0 | núcleo |
| Elétron (e⁻) | − | eletrosfera |

```diagram
mate-media:media/demo-estrutura-atomo.svg
```

- **Número atômico (Z)** = nº de prótons — é a *identidade* do elemento.
- **Número de massa (A)** = prótons + nêutrons.
- Então: **nêutrons = A − Z** (essa conta cai direto no ENEM).

```formula
A = Z + N        N = A − Z
```

**Navegando na tabela** (ela é fornecida na prova):

- **Colunas = grupos** — mesma coluna reage de forma parecida (grupo 18, gases nobres, não reage).
- **Linhas = períodos** — cada linha é um nível de energia.
- **Metais** à esquerda (conduzem eletricidade); **não metais** à direita.

**Atenção:** átomo neutro tem o mesmo número de prótons e elétrons.
'''),
    _exFuvest.toExerciseBlock(),
    _exUnitins.toExerciseBlock(),
    ContentBlock(id: 'aula1-c6', contentMarkdown: r'''## O que vimos

- **Matéria:** tem massa e ocupa espaço, em três estados físicos.
- **Substâncias puras** (simples e compostas) × **misturas** (homogêneas e heterogêneas).
- **Quatro técnicas de separação** e quando usar cada uma.
- **Estrutura do átomo:** próton, nêutron, elétron — e as contas de Z e A.
- **Tabela periódica:** como navegar sem decorar.

**Próxima aula:** Funções Inorgânicas e Ácido-Base.
'''),
  ],
);
