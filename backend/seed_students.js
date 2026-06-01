const students = [
  { nom: "COMPAORE", prenom: "W. Aubin", email: "compaoreaubin@gmail.com" },
  { nom: "CONGOMBO", prenom: "Soumaila", email: "congombosoumaila@gmail.com" },
  { nom: "COULIBALY", prenom: "Wilfried Patrick", email: "coulibalywilfried@gmail.com" },
  { nom: "DARGA", prenom: "Sokuma Noël", email: "dargasokuma@gmail.com" },
  { nom: "DARGANI", prenom: "Charlène Olivia", email: "darganicharlene@gmail.com" },
  { nom: "DIALLO", prenom: "Belco", email: "diallobelco@gmail.com" },
  { nom: "DIALLO", prenom: "Tasséré", email: "diallotassere@gmail.com" },
  { nom: "DIAWARA", prenom: "M. Fadel", email: "diawarafadel@gmail.com" },
  { nom: "DICKO", prenom: "Alou", email: "dickoalou@gmail.com" },
  { nom: "DJEKOMPTE", prenom: "M. Jessica Thérèse", email: "djekomptejessica@gmail.com" },
  { nom: "DRABO", prenom: "N. Kadidia Yasmine", email: "drabokadidia@gmail.com" },
  { nom: "ILBOUDO", prenom: "B. Jules", email: "ilboudojules@gmail.com" },
  { nom: "KABORE", prenom: "Alida", email: "kaborealida@gmail.com" },
  { nom: "KANTAGBA", prenom: "L. Oumarou", email: "kantagbaoumarou@gmail.com" },
  { nom: "KAMBELE", prenom: "Oumarou", email: "kambeleoumarou@gmail.com" },
  { nom: "KIEMDE", prenom: "Lucien", email: "kiemdelucien@gmail.com" },
  { nom: "KONFE", prenom: "Adama", email: "konfeadama@gmail.com" },
  { nom: "NABA", prenom: "Albert", email: "nabaalbert@gmail.com" },
  { nom: "OUANGA", prenom: "Robert", email: "ouangarobert@gmail.com" },
  { nom: "OUEDRAOGO", prenom: "Elodie", email: "ouedraogoelodie@gmail.com" },
  { nom: "SAVADOGO", prenom: "Souhayouba", email: "savadogosouhayouba@gmail.com" },
  { nom: "SAWADOGO", prenom: "Khaled", email: "sawadogokhaled@gmail.com" },
  { nom: "SAWADOGO", prenom: "Nathanael", email: "sawadogonathanael@gmail.com" },
  { nom: "SOME", prenom: "Elvis", email: "someelvis@gmail.com" },
  { nom: "SOULAMA", prenom: "Joel", email: "soulamajoel@gmail.com" },
  { nom: "SOULI", prenom: "Anicet", email: "soulianicet@gmail.com" },
  { nom: "TRAORE", prenom: "Emmanuel", email: "traoreemmanuel@gmail.com" },
  { nom: "TRAORE", prenom: "Sié Donald", email: "traoresiedonald@gmail.com" },
  { nom: "YAMEOGO", prenom: "Hermane", email: "yameogohermane@gmail.com" }
];

async function registerAll() {
  for (let i = 0; i < students.length; i++) {
    const st = students[i];
    const ine = `N032123${(312 + i)}`;
    
    // Convert accents properly in email just in case though the manual ones look fine
    const payload = {
      nom: st.nom,
      prenom: st.prenom,
      dateNaissance: "2000-01-01",
      email: st.email.toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, ""),
      motDePasse: "pass123",
      ine: ine,
      filiere: "MIAGE",
      niveau: "MASTER"
    };

    try {
      const res = await fetch("http://localhost:8080/api/auth/register-etudiant", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
      });
      const data = await res.json();
      console.log(`Registered ${st.nom} ${st.prenom}:`, res.status, data);
    } catch (err) {
      console.error(`Failed ${st.nom}`, err);
    }
  }
}

registerAll();
