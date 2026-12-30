WITH q AS (
    SELECT id, skill, cefr_level, substring(id from '([0-9]{3})$')::int AS n
    FROM placement_questions
    WHERE id LIKE 'VOC\_%' ESCAPE '\'
)
UPDATE placement_questions p
SET question_text = CASE q.cefr_level
        WHEN 'A1' THEN (ARRAY[
            'Choose the word that means "ngoi nha".',
            'Choose the word that means "mau xanh duong".',
            'Choose the word that means "con meo".',
            'Choose the word that means "truong hoc".',
            'Choose the word that means "an".'
        ])[q.n]
        WHEN 'A2' THEN (ARRAY[
            'Choose the best collocation: I usually _____ breakfast at seven.',
            'Choose the best phrase: We _____ the bus to work.',
            'Choose the best phrase: Please _____ your homework before dinner.',
            'Choose the best word: She wants to _____ shopping this afternoon.',
            'Choose the best word: Can you _____ a photo of us?'
        ])[q.n]
        WHEN 'B1' THEN (ARRAY[
            'Choose the phrase closest in meaning to "improve".',
            'Choose the phrase closest in meaning to "reduce".',
            'Choose the phrase closest in meaning to "borrow".',
            'Choose the phrase closest in meaning to "depend on".',
            'Choose the phrase closest in meaning to "explain".'
        ])[q.n]
        WHEN 'B2' THEN (ARRAY[
            'Choose the best meaning of "reliable".',
            'Choose the best meaning of "temporary".',
            'Choose the best meaning of "accurate".',
            'Choose the best meaning of "significant".',
            'Choose the best meaning of "approach".'
        ])[q.n]
        WHEN 'C1' THEN (ARRAY[
            'Choose the closest meaning of "ambiguous".',
            'Choose the closest meaning of "inevitable".',
            'Choose the closest meaning of "coherent".',
            'Choose the closest meaning of "substantial".',
            'Choose the closest meaning of "perspective".'
        ])[q.n]
        ELSE (ARRAY[
            'Choose the closest meaning of "meticulous".',
            'Choose the closest meaning of "ubiquitous".',
            'Choose the closest meaning of "contentious".',
            'Choose the closest meaning of "undermine".',
            'Choose the closest meaning of "ramifications".'
        ])[q.n]
    END,
    options_json = CASE q.cefr_level || ':' || q.n
        WHEN 'A1:1' THEN '["house","water","chair","green"]'::jsonb
        WHEN 'A1:2' THEN '["blue","red","door","milk"]'::jsonb
        WHEN 'A1:3' THEN '["cat","book","rain","happy"]'::jsonb
        WHEN 'A1:4' THEN '["school","window","fish","slow"]'::jsonb
        WHEN 'A1:5' THEN '["eat","sleep","write","open"]'::jsonb
        WHEN 'A2:1' THEN '["have","do","make","take"]'::jsonb
        WHEN 'A2:2' THEN '["take","make","do","have"]'::jsonb
        WHEN 'A2:3' THEN '["do","make","take","get"]'::jsonb
        WHEN 'A2:4' THEN '["go","make","take","have"]'::jsonb
        WHEN 'A2:5' THEN '["take","do","make","go"]'::jsonb
        WHEN 'B1:1' THEN '["get better","get worse","remove","forget"]'::jsonb
        WHEN 'B1:2' THEN '["make smaller","make louder","delay","invite"]'::jsonb
        WHEN 'B1:3' THEN '["use and return later","buy forever","throw away","repair"]'::jsonb
        WHEN 'B1:4' THEN '["be affected by","argue with","escape from","look after"]'::jsonb
        WHEN 'B1:5' THEN '["make clear","make secret","make expensive","make late"]'::jsonb
        WHEN 'B2:1' THEN '["can be trusted","quick to change","hard to see","very expensive"]'::jsonb
        WHEN 'B2:2' THEN '["lasting for a short time","extremely heavy","very honest","impossible"]'::jsonb
        WHEN 'B2:3' THEN '["correct and exact","friendly","dangerous","ordinary"]'::jsonb
        WHEN 'B2:4' THEN '["important or large enough to notice","easy to ignore","recently invented","physically small"]'::jsonb
        WHEN 'B2:5' THEN '["a method or way of dealing with something","a loud noise","a legal document","a short delay"]'::jsonb
        WHEN 'C1:1' THEN '["unclear or having more than one meaning","completely certain","highly emotional","extremely dangerous"]'::jsonb
        WHEN 'C1:2' THEN '["certain to happen","easy to prevent","rarely discussed","poorly written"]'::jsonb
        WHEN 'C1:3' THEN '["logical and consistent","quick and careless","angry","hidden"]'::jsonb
        WHEN 'C1:4' THEN '["large in amount or importance","almost empty","temporary","accidental"]'::jsonb
        WHEN 'C1:5' THEN '["a way of thinking about something","a type of payment","a fixed rule","a minor error"]'::jsonb
        WHEN 'C2:1' THEN '["extremely careful and detailed","careless","temporary","angry"]'::jsonb
        WHEN 'C2:2' THEN '["present everywhere","rare and hidden","easy to damage","officially forbidden"]'::jsonb
        WHEN 'C2:3' THEN '["causing disagreement","widely accepted","physically fragile","easy to measure"]'::jsonb
        WHEN 'C2:4' THEN '["weaken gradually","support strongly","describe briefly","move quickly"]'::jsonb
        ELSE '["possible consequences","decorative details","daily habits","spoken instructions"]'::jsonb
    END,
    answer_text = CASE q.cefr_level || ':' || q.n
        WHEN 'A1:1' THEN 'house' WHEN 'A1:2' THEN 'blue' WHEN 'A1:3' THEN 'cat' WHEN 'A1:4' THEN 'school' WHEN 'A1:5' THEN 'eat'
        WHEN 'A2:1' THEN 'have' WHEN 'A2:2' THEN 'take' WHEN 'A2:3' THEN 'do' WHEN 'A2:4' THEN 'go' WHEN 'A2:5' THEN 'take'
        WHEN 'B1:1' THEN 'get better' WHEN 'B1:2' THEN 'make smaller' WHEN 'B1:3' THEN 'use and return later' WHEN 'B1:4' THEN 'be affected by' WHEN 'B1:5' THEN 'make clear'
        WHEN 'B2:1' THEN 'can be trusted' WHEN 'B2:2' THEN 'lasting for a short time' WHEN 'B2:3' THEN 'correct and exact' WHEN 'B2:4' THEN 'important or large enough to notice' WHEN 'B2:5' THEN 'a method or way of dealing with something'
        WHEN 'C1:1' THEN 'unclear or having more than one meaning' WHEN 'C1:2' THEN 'certain to happen' WHEN 'C1:3' THEN 'logical and consistent' WHEN 'C1:4' THEN 'large in amount or importance' WHEN 'C1:5' THEN 'a way of thinking about something'
        WHEN 'C2:1' THEN 'extremely careful and detailed' WHEN 'C2:2' THEN 'present everywhere' WHEN 'C2:3' THEN 'causing disagreement' WHEN 'C2:4' THEN 'weaken gradually'
        ELSE 'possible consequences'
    END,
    explanation = 'This answer matches the target vocabulary item or collocation.'
FROM q
WHERE p.id = q.id;

WITH q AS (
    SELECT id, cefr_level, substring(id from '([0-9]{3})$')::int AS n
    FROM placement_questions
    WHERE id LIKE 'GRA\_%' ESCAPE '\'
)
UPDATE placement_questions p
SET question_text = CASE q.cefr_level
        WHEN 'A1' THEN (ARRAY[
            'Choose the correct sentence.',
            'Choose the correct plural form.',
            'Choose the correct article.',
            'Choose the correct subject pronoun.',
            'Choose the correct present simple verb.'
        ])[q.n]
        WHEN 'A2' THEN (ARRAY[
            'Yesterday, I _____ to school by bus.',
            'This bag is _____ than that one.',
            'We are _____ visit our grandparents tomorrow.',
            'There _____ some apples on the table.',
            'She speaks English _____.'
        ])[q.n]
        WHEN 'B1' THEN (ARRAY[
            'If it rains tomorrow, we _____ at home.',
            'I _____ this film twice.',
            'The report _____ by the manager yesterday.',
            'This is the teacher _____ helped me.',
            'He said he _____ busy.'
        ])[q.n]
        WHEN 'B2' THEN (ARRAY[
            'If I had more time, I _____ a new language.',
            'The meeting was cancelled, _____ surprised everyone.',
            'By next July, she _____ here for five years.',
            'The proposal needs to _____ before approval.',
            'No sooner had we arrived _____ the rain started.'
        ])[q.n]
        WHEN 'C1' THEN (ARRAY[
            'Had I known about the problem, I _____ you earlier.',
            'Choose the sentence with correct negative adverbial inversion.',
            'It is essential that every applicant _____ the form.',
            '_____ by the delay, the team changed its plan.',
            'If she had accepted the role, she _____ abroad now.'
        ])[q.n]
        ELSE (ARRAY[
            'Choose the most natural sentence with emphatic inversion.',
            'Choose the most precise reduced relative clause.',
            'Choose the best sentence with a concessive clause.',
            'Choose the most natural mixed conditional sentence.',
            'Choose the sentence with the clearest advanced nominalisation.'
        ])[q.n]
    END,
    options_json = CASE q.cefr_level || ':' || q.n
        WHEN 'A1:1' THEN '["She is a student.","She are a student.","She be a student.","She am a student."]'::jsonb
        WHEN 'A1:2' THEN '["children","childs","childes","child"]'::jsonb
        WHEN 'A1:3' THEN '["an apple","a apple","the apple eat","apple an"]'::jsonb
        WHEN 'A1:4' THEN '["They are friends.","Them are friends.","Their are friends.","There are friends."]'::jsonb
        WHEN 'A1:5' THEN '["He plays football.","He play football.","He playing football.","He played football yesterday."]'::jsonb
        WHEN 'A2:1' THEN '["went","go","goes","going"]'::jsonb
        WHEN 'A2:2' THEN '["heavier","heavy","heaviest","more heavy"]'::jsonb
        WHEN 'A2:3' THEN '["going to","will to","go to","went to"]'::jsonb
        WHEN 'A2:4' THEN '["are","is","be","was"]'::jsonb
        WHEN 'A2:5' THEN '["well","good","best","better"]'::jsonb
        WHEN 'B1:1' THEN '["will stay","stay","stayed","would stay"]'::jsonb
        WHEN 'B1:2' THEN '["have seen","saw","see","was seeing"]'::jsonb
        WHEN 'B1:3' THEN '["was written","wrote","is writing","has write"]'::jsonb
        WHEN 'B1:4' THEN '["who","which","where","what"]'::jsonb
        WHEN 'B1:5' THEN '["was","is","will be","has been"]'::jsonb
        WHEN 'B2:1' THEN '["would learn","learn","will learn","learned"]'::jsonb
        WHEN 'B2:2' THEN '["which","who","where","whose"]'::jsonb
        WHEN 'B2:3' THEN '["will have worked","will work","worked","has worked"]'::jsonb
        WHEN 'B2:4' THEN '["be revised","revise","revising","revised"]'::jsonb
        WHEN 'B2:5' THEN '["than","when","that","then"]'::jsonb
        WHEN 'C1:1' THEN '["would have contacted","would contact","contacted","had contacted"]'::jsonb
        WHEN 'C1:2' THEN '["Rarely have we seen such a change.","Rarely we have seen such a change.","Rarely have seen we such a change.","Rarely we seen have such a change."]'::jsonb
        WHEN 'C1:3' THEN '["submit","submits","submitted","will submit"]'::jsonb
        WHEN 'C1:4' THEN '["Frustrated","Frustrating","To frustrate","Having frustrate"]'::jsonb
        WHEN 'C1:5' THEN '["would be living","will live","would have lived","lives"]'::jsonb
        WHEN 'C2:1' THEN '["Only after the audit did they admit the error.","Only after the audit they admitted the error.","Only after did they admit the audit error.","Only they admitted after the audit the error."]'::jsonb
        WHEN 'C2:2' THEN '["The data collected in 2025 was reviewed.","The data was collected in 2025 reviewed.","Collected the data in 2025 was reviewed.","The reviewed data collecting in 2025."]'::jsonb
        WHEN 'C2:3' THEN '["Although costly, the plan may be necessary.","Although it costly, the plan may be necessary.","Costly although, the plan may be necessary.","Although being cost, the plan may be necessary."]'::jsonb
        WHEN 'C2:4' THEN '["If he had taken the offer, he would be leading the team now.","If he took the offer, he would have led the team now.","If he had taken the offer, he will lead the team now.","If he takes the offer, he would be leading now."]'::jsonb
        ELSE '["The committee rejected the proposal because of its impracticality.","The committee rejected because impractical the proposal.","The impractical proposal rejected the committee.","The rejection committee was proposal impracticality."]'::jsonb
    END,
    answer_text = CASE q.cefr_level || ':' || q.n
        WHEN 'A1:1' THEN 'She is a student.' WHEN 'A1:2' THEN 'children' WHEN 'A1:3' THEN 'an apple' WHEN 'A1:4' THEN 'They are friends.' WHEN 'A1:5' THEN 'He plays football.'
        WHEN 'A2:1' THEN 'went' WHEN 'A2:2' THEN 'heavier' WHEN 'A2:3' THEN 'going to' WHEN 'A2:4' THEN 'are' WHEN 'A2:5' THEN 'well'
        WHEN 'B1:1' THEN 'will stay' WHEN 'B1:2' THEN 'have seen' WHEN 'B1:3' THEN 'was written' WHEN 'B1:4' THEN 'who' WHEN 'B1:5' THEN 'was'
        WHEN 'B2:1' THEN 'would learn' WHEN 'B2:2' THEN 'which' WHEN 'B2:3' THEN 'will have worked' WHEN 'B2:4' THEN 'be revised' WHEN 'B2:5' THEN 'than'
        WHEN 'C1:1' THEN 'would have contacted' WHEN 'C1:2' THEN 'Rarely have we seen such a change.' WHEN 'C1:3' THEN 'submit' WHEN 'C1:4' THEN 'Frustrated' WHEN 'C1:5' THEN 'would be living'
        WHEN 'C2:1' THEN 'Only after the audit did they admit the error.' WHEN 'C2:2' THEN 'The data collected in 2025 was reviewed.' WHEN 'C2:3' THEN 'Although costly, the plan may be necessary.' WHEN 'C2:4' THEN 'If he had taken the offer, he would be leading the team now.'
        ELSE 'The committee rejected the proposal because of its impracticality.'
    END,
    explanation = 'The answer follows the grammar pattern expected at this CEFR level.'
FROM q
WHERE p.id = q.id;

WITH q AS (
    SELECT id, cefr_level, substring(id from '([0-9]{3})$')::int AS n
    FROM placement_questions
    WHERE id LIKE 'REA\_%' ESCAPE '\'
)
UPDATE placement_questions p
SET question_text = CASE q.cefr_level
        WHEN 'A1' THEN (ARRAY['What color is Mia''s room?','Who lives with Mia?','What grows beside the front door?','Where does Mia live?','Which detail is true about the house?'])[q.n]
        WHEN 'A2' THEN (ARRAY['Where is the cafe?','When does Anna finish work?','What does Anna enjoy?','What time does Anna start?','Who does Anna meet at work?'])[q.n]
        WHEN 'B1' THEN (ARRAY['What problem do many students have at home?','What can improve concentration?','Why are short breaks useful in the passage?','Which devices interrupt attention?','What is the main advice of the passage?'])[q.n]
        WHEN 'B2' THEN (ARRAY['What does remote work offer?','What do successful remote teams need?','What may weaken without good habits?','Why are check-ins important?','What is the main contrast in the passage?'])[q.n]
        WHEN 'C1' THEN (ARRAY['What determines technology''s social impact?','What does the passage say innovation is not?','Which risk is mentioned about advantages?','What does access influence?','What is the author''s main point?'])[q.n]
        ELSE (ARRAY['Why did the policy fail?','What was missing from the policy mechanisms?','What can aspiration without clarity produce?','Which quality did the policy not lack?','What is the author''s main criticism?'])[q.n]
    END,
    options_json = CASE q.cefr_level || ':' || q.n
        WHEN 'A1:1' THEN '["blue","red","green","yellow"]'::jsonb
        WHEN 'A1:2' THEN '["her mother and brother","her teacher","two friends","her father only"]'::jsonb
        WHEN 'A1:3' THEN '["a large tree","a small cafe","a red bike","a station"]'::jsonb
        WHEN 'A1:4' THEN '["in a small house","in a school","near a station","beside a cafe"]'::jsonb
        WHEN 'A1:5' THEN '["It has a tree near the front door.","It is blue.","It is beside a station.","It has no rooms."]'::jsonb
        WHEN 'A2:1' THEN '["near the station","in a hotel","next to a school","inside a museum"]'::jsonb
        WHEN 'A2:2' THEN '["at three","at eight","at seven","at midnight"]'::jsonb
        WHEN 'A2:3' THEN '["meeting friendly travelers","working at night","earning a fortune","living at the station"]'::jsonb
        WHEN 'A2:4' THEN '["at eight","at three","at seven","at ten"]'::jsonb
        WHEN 'A2:5' THEN '["friendly travelers","young students","her brothers","museum guides"]'::jsonb
        WHEN 'B1:1' THEN '["phones and games interrupt attention","students lack books","breaks are forbidden","home is always quiet"]'::jsonb
        WHEN 'B1:2' THEN '["short focused sessions with brief breaks","studying without stopping","using more games","turning on the phone"]'::jsonb
        WHEN 'B1:3' THEN '["they support concentration","they replace homework","they make phones louder","they remove all work"]'::jsonb
        WHEN 'B1:4' THEN '["phones and games","books and pens","teachers and friends","breaks and water"]'::jsonb
        WHEN 'B1:5' THEN '["study in short focused blocks","avoid all breaks","study only at school","play games first"]'::jsonb
        WHEN 'B2:1' THEN '["flexibility","higher salaries","free equipment","shorter projects"]'::jsonb
        WHEN 'B2:2' THEN '["clear expectations, check-ins, and trust","no communication","daily travel","less flexibility"]'::jsonb
        WHEN 'B2:3' THEN '["communication and team culture","office furniture","internet speed","salary records"]'::jsonb
        WHEN 'B2:4' THEN '["they help communication stay clear","they remove all flexibility","they replace trust","they prevent remote work"]'::jsonb
        WHEN 'B2:5' THEN '["flexibility can help, but teams still need structure","remote work is always harmful","offices should close forever","trust is unnecessary"]'::jsonb
        WHEN 'C1:1' THEN '["implementation, access, and distribution","speed alone","advertising","technical novelty only"]'::jsonb
        WHEN 'C1:2' THEN '["inherently beneficial","always dangerous","impossible to regulate","limited to rich countries"]'::jsonb
        WHEN 'C1:3' THEN '["benefits may be concentrated among a few groups","advantages always disappear","innovation stops immediately","access is automatic"]'::jsonb
        WHEN 'C1:4' THEN '["whether benefits are shared widely","the color of devices","how fast people type","the price of books"]'::jsonb
        WHEN 'C1:5' THEN '["technology needs fair implementation to be beneficial","innovation is never useful","access is irrelevant","distribution cannot change impact"]'::jsonb
        WHEN 'C2:1' THEN '["its mechanisms were too vague to command trust","it lacked ambition","it was inexpensive","the public never saw it"]'::jsonb
        WHEN 'C2:2' THEN '["operational clarity","public ambition","symbolic language","institutional resistance"]'::jsonb
        WHEN 'C2:3' THEN '["resistance rather than reform","automatic trust","faster approval","complete agreement"]'::jsonb
        WHEN 'C2:4' THEN '["ambition","clarity","trust","implementation"]'::jsonb
        ELSE '["ambitious language without clear mechanisms is weak","all policy ambition is harmful","institutions never resist","trust is irrelevant"]'::jsonb
    END,
    answer_text = CASE q.cefr_level || ':' || q.n
        WHEN 'A1:1' THEN 'blue' WHEN 'A1:2' THEN 'her mother and brother' WHEN 'A1:3' THEN 'a large tree' WHEN 'A1:4' THEN 'in a small house' WHEN 'A1:5' THEN 'It has a tree near the front door.'
        WHEN 'A2:1' THEN 'near the station' WHEN 'A2:2' THEN 'at three' WHEN 'A2:3' THEN 'meeting friendly travelers' WHEN 'A2:4' THEN 'at eight' WHEN 'A2:5' THEN 'friendly travelers'
        WHEN 'B1:1' THEN 'phones and games interrupt attention' WHEN 'B1:2' THEN 'short focused sessions with brief breaks' WHEN 'B1:3' THEN 'they support concentration' WHEN 'B1:4' THEN 'phones and games' WHEN 'B1:5' THEN 'study in short focused blocks'
        WHEN 'B2:1' THEN 'flexibility' WHEN 'B2:2' THEN 'clear expectations, check-ins, and trust' WHEN 'B2:3' THEN 'communication and team culture' WHEN 'B2:4' THEN 'they help communication stay clear' WHEN 'B2:5' THEN 'flexibility can help, but teams still need structure'
        WHEN 'C1:1' THEN 'implementation, access, and distribution' WHEN 'C1:2' THEN 'inherently beneficial' WHEN 'C1:3' THEN 'benefits may be concentrated among a few groups' WHEN 'C1:4' THEN 'whether benefits are shared widely' WHEN 'C1:5' THEN 'technology needs fair implementation to be beneficial'
        WHEN 'C2:1' THEN 'its mechanisms were too vague to command trust' WHEN 'C2:2' THEN 'operational clarity' WHEN 'C2:3' THEN 'resistance rather than reform' WHEN 'C2:4' THEN 'ambition'
        ELSE 'ambitious language without clear mechanisms is weak'
    END,
    explanation = 'The answer is supported by the reading passage.'
FROM q
WHERE p.id = q.id;

WITH q AS (
    SELECT id, cefr_level, substring(id from '([0-9]{3})$')::int AS n
    FROM placement_questions
    WHERE id LIKE 'LIS\_%' ESCAPE '\'
)
UPDATE placement_questions p
SET question_text = CASE q.cefr_level
        WHEN 'A1' THEN (ARRAY['What does Ben have?','What color is Ben''s bike?','How old is Ben?','Where does Ben ride every morning?','When does Ben ride his bike?'])[q.n]
        WHEN 'A2' THEN (ARRAY['Where is Sarah going?','When will Sarah cook dinner?','What does Sarah need?','When is Sarah going shopping?','Which food is mentioned?'])[q.n]
        WHEN 'B1' THEN (ARRAY['Where did Daniel go?','Who did Daniel travel with?','What changed the hiking plan?','What did they do instead of hiking?','What food did they try?'])[q.n]
        WHEN 'B2' THEN (ARRAY['Why does the speaker support flexible work?','What should teams do occasionally?','What does in-person time help maintain?','What kind of problems are mentioned?','What is the speaker''s balanced view?'])[q.n]
        WHEN 'C1' THEN (ARRAY['What does the proposal depend on?','What could burden lower-income residents?','What does the speaker think about the proposal?','What alternative is necessary?','What is the main concern?'])[q.n]
        ELSE (ARRAY['What does the speaker question?','What was the reform praised for?','What may remain unchanged?','What kind of commitments are mentioned?','What is the main implication?'])[q.n]
    END,
    options_json = CASE q.cefr_level || ':' || q.n
        WHEN 'A1:1' THEN '["a red bike","a blue bus","a green car","a black train"]'::jsonb
        WHEN 'A1:2' THEN '["red","blue","green","black"]'::jsonb
        WHEN 'A1:3' THEN '["ten","seven","eight","twelve"]'::jsonb
        WHEN 'A1:4' THEN '["to school","to the cafe","to the supermarket","to the museum"]'::jsonb
        WHEN 'A1:5' THEN '["every morning","every night","on Sunday only","after dinner"]'::jsonb
        WHEN 'A2:1' THEN '["to the supermarket","to the station","to school","to a museum"]'::jsonb
        WHEN 'A2:2' THEN '["at seven","at eight","at three","at noon"]'::jsonb
        WHEN 'A2:3' THEN '["milk, bread, and apples","coffee and rice","books and pens","shoes and a bag"]'::jsonb
        WHEN 'A2:4' THEN '["after work","before breakfast","at midnight","on Sunday morning"]'::jsonb
        WHEN 'A2:5' THEN '["apples","fish","cheese","rice"]'::jsonb
        WHEN 'B1:1' THEN '["a coastal town","a mountain village","a large airport","a city office"]'::jsonb
        WHEN 'B1:2' THEN '["two friends","his family","one teacher","four colleagues"]'::jsonb
        WHEN 'B1:3' THEN '["rain","a closed station","lost tickets","hot weather"]'::jsonb
        WHEN 'B1:4' THEN '["explored a museum","stayed at home","worked online","went swimming"]'::jsonb
        WHEN 'B1:5' THEN '["local food","fast food from home","airport snacks","school lunch"]'::jsonb
        WHEN 'B2:1' THEN '["it saves commuting time","it increases traffic","it removes all meetings","it makes work shorter"]'::jsonb
        WHEN 'B2:2' THEN '["meet in person occasionally","never meet","travel every day","avoid difficult problems"]'::jsonb
        WHEN 'B2:3' THEN '["trust","salary","office rent","software licenses"]'::jsonb
        WHEN 'B2:4' THEN '["difficult problems","simple emails","lunch plans","holiday bookings"]'::jsonb
        WHEN 'B2:5' THEN '["flexible work helps, but some in-person contact matters","remote work should end","commuting is always best","trust is automatic"]'::jsonb
        WHEN 'C1:1' THEN '["affordable alternatives","symbolic commitments","faster cars","higher parking fees only"]'::jsonb
        WHEN 'C1:2' THEN '["restricting cars without better public transport","building parks","reducing noise","adding bike lanes only"]'::jsonb
        WHEN 'C1:3' THEN '["ambitious but dependent on practical support","completely pointless","already perfect","unrelated to transport"]'::jsonb
        WHEN 'C1:4' THEN '["improved public transport","more private cars","fewer residents","higher fines only"]'::jsonb
        WHEN 'C1:5' THEN '["fairness for lower-income residents","tourism","road color","office culture"]'::jsonb
        WHEN 'C2:1' THEN '["whether symbolic commitments can survive unchanged incentives","whether the reform had any vision","whether institutions disappeared","whether incentives already changed"]'::jsonb
        WHEN 'C2:2' THEN '["its vision","its low cost","its immediate results","its simple language"]'::jsonb
        WHEN 'C2:3' THEN '["institutional incentives","public transport","audio quality","speaker identity"]'::jsonb
        WHEN 'C2:4' THEN '["symbolic commitments","daily routines","technical manuals","travel plans"]'::jsonb
        ELSE '["vision alone may not overcome unchanged incentives","symbols guarantee success","institutions always change quickly","the reform lacked ambition"]'::jsonb
    END,
    answer_text = CASE q.cefr_level || ':' || q.n
        WHEN 'A1:1' THEN 'a red bike' WHEN 'A1:2' THEN 'red' WHEN 'A1:3' THEN 'ten' WHEN 'A1:4' THEN 'to school' WHEN 'A1:5' THEN 'every morning'
        WHEN 'A2:1' THEN 'to the supermarket' WHEN 'A2:2' THEN 'at seven' WHEN 'A2:3' THEN 'milk, bread, and apples' WHEN 'A2:4' THEN 'after work' WHEN 'A2:5' THEN 'apples'
        WHEN 'B1:1' THEN 'a coastal town' WHEN 'B1:2' THEN 'two friends' WHEN 'B1:3' THEN 'rain' WHEN 'B1:4' THEN 'explored a museum' WHEN 'B1:5' THEN 'local food'
        WHEN 'B2:1' THEN 'it saves commuting time' WHEN 'B2:2' THEN 'meet in person occasionally' WHEN 'B2:3' THEN 'trust' WHEN 'B2:4' THEN 'difficult problems' WHEN 'B2:5' THEN 'flexible work helps, but some in-person contact matters'
        WHEN 'C1:1' THEN 'affordable alternatives' WHEN 'C1:2' THEN 'restricting cars without better public transport' WHEN 'C1:3' THEN 'ambitious but dependent on practical support' WHEN 'C1:4' THEN 'improved public transport' WHEN 'C1:5' THEN 'fairness for lower-income residents'
        WHEN 'C2:1' THEN 'whether symbolic commitments can survive unchanged incentives' WHEN 'C2:2' THEN 'its vision' WHEN 'C2:3' THEN 'institutional incentives' WHEN 'C2:4' THEN 'symbolic commitments'
        ELSE 'vision alone may not overcome unchanged incentives'
    END,
    explanation = 'The answer reflects the detail or inference from the audio.'
FROM q
WHERE p.id = q.id;
