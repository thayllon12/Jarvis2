use bevy::prelude::*;

#[derive(Component)]
struct Player;
#[derive(Component)]
struct FollowCamera;
#[derive(Component)]
struct ResourceNode { wood: bool }
#[derive(Component)]
struct Hud;
#[derive(Component, Clone, Copy)]
enum GameButton { Forward, Back, Left, Right, Gather, Build }
#[derive(Resource)]
struct GameState { wood: u32, stone: u32, hunger: f32, thirst: f32, day: f32, message: String }


#[derive(Resource)]
struct WorldMaterials {
    grass: Handle<StandardMaterial>,
    dark_grass: Handle<StandardMaterial>,
    bark: Handle<StandardMaterial>,
    leaves: Handle<StandardMaterial>,
    stone: Handle<StandardMaterial>,
    sand: Handle<StandardMaterial>,
    wood: Handle<StandardMaterial>,
    fire: Handle<StandardMaterial>,
}

#[bevy_main]
pub fn main() {
    start_game();
}

pub fn start_game() {
    App::new()
        .add_plugins(DefaultPlugins.set(WindowPlugin {
            primary_window: Some(Window {
                title: "SELVA — Fronteira Selvagem".into(),
                resolution: (1600, 900).into(),
                resizable: true,
                ..default()
            }),
            ..default()
        }))
        .insert_resource(ClearColor(Color::srgb(0.48, 0.70, 0.82)))
        .add_systems(Startup, (setup, setup_game_ui))
        .insert_resource(GameState { wood: 0, stone: 0, hunger: 100.0, thirst: 100.0, day: 0.0, message: "Explore a ilha e colete recursos.".into() })
        .add_systems(Update, (player_movement, camera_follow, animate_fire, gather_resources, build_shelter, survival_tick, update_hud, day_cycle))
        .run();
}

fn setup(
    mut commands: Commands,
    mut meshes: ResMut<Assets<Mesh>>,
    mut materials: ResMut<Assets<StandardMaterial>>,
) {
    let mats = WorldMaterials {
        grass: materials.add(StandardMaterial { base_color: Color::srgb(0.16, 0.31, 0.19), perceptual_roughness: 1.0, ..default() }),
        dark_grass: materials.add(Color::srgb(0.10, 0.22, 0.14)),
        bark: materials.add(Color::srgb(0.25, 0.15, 0.09)),
        leaves: materials.add(StandardMaterial { base_color: Color::srgb(0.12, 0.29, 0.16), perceptual_roughness: 0.92, ..default() }),
        stone: materials.add(StandardMaterial { base_color: Color::srgb(0.32, 0.36, 0.37), perceptual_roughness: 0.96, ..default() }),
        sand: materials.add(Color::srgb(0.69, 0.59, 0.39)),
        wood: materials.add(Color::srgb(0.38, 0.23, 0.13)),
        fire: materials.add(StandardMaterial { base_color: Color::srgb(1.0, 0.31, 0.055), emissive: LinearRgba::new(7.0, 1.4, 0.12, 1.0), ..default() }),
    };

    commands.spawn((
        DirectionalLight {
            illuminance: 18_000.0,
            shadow_maps_enabled: true,
            ..default()
        },
        Transform::from_xyz(-70.0, 100.0, 45.0).looking_at(Vec3::ZERO, Vec3::Y),
    ));

    // Ilha, praia e oceano.
    commands.spawn((Mesh3d(meshes.add(Plane3d::default().mesh().size(260.0, 260.0))), MeshMaterial3d(materials.add(Color::srgb(0.025, 0.20, 0.29))), Transform::from_xyz(0.0, -1.7, 0.0)));
    commands.spawn((Mesh3d(meshes.add(Cylinder::new(68.0, 5.0))), MeshMaterial3d(materials.add(Color::srgb(0.24, 0.31, 0.18))), Transform::from_xyz(0.0, -1.0, 0.0)));
    commands.spawn((Mesh3d(meshes.add(Cylinder::new(72.0, 1.3))), MeshMaterial3d(materials.add(Color::srgb(0.67, 0.56, 0.36))), Transform::from_xyz(0.0, 0.7, 0.0)));
    commands.spawn((Mesh3d(meshes.add(Cylinder::new(65.0, 1.5))), MeshMaterial3d(materials.add(Color::srgb(0.16, 0.32, 0.18))), Transform::from_xyz(0.0, 1.7, 0.0)));

    // Relevo rochoso e morros ao fundo.
    for (x, z, scale) in [(-37.0, -28.0, 1.0), (32.0, -35.0, 1.25), (42.0, 18.0, 0.9), (-43.0, 24.0, 1.1), (0.0, -48.0, 1.4)] {
        commands.spawn((Mesh3d(meshes.add(Sphere::new(12.0))), MeshMaterial3d(materials.add(Color::srgb(0.20, 0.27, 0.22))), Transform::from_xyz(x, 7.0, z).with_scale(Vec3::new(1.5 * scale, 0.9 * scale, 1.1 * scale))));
    }

    // Floresta procedural determinística, com troncos e copas em camadas.
    let tree_positions = [
        (-25.,-18.),(-19.,-30.),(-32.,-7.),(-12.,-35.),(16.,-27.),(27.,-17.),(35.,-3.),
        (28.,12.),(18.,27.),(3.,34.),(-13.,27.),(-30.,18.),(-39.,-18.),(40.,30.),
        (-7.,-20.),(8.,-12.),(38.,-30.),(-39.,8.),(0.,43.),(24.,-40.),(-23.,40.)
    ];
    for (i, (x,z)) in tree_positions.into_iter().enumerate() {
        let h = 5.0 + (i % 4) as f32 * 0.8;
        commands.spawn((Mesh3d(meshes.add(Cylinder::new(0.42, h))), MeshMaterial3d(mats.bark.clone()), Transform::from_xyz(x, 2.2 + h * 0.5, z)));
        for layer in 0..3 {
            let r = 2.5 - layer as f32 * 0.42;
            commands.spawn((Mesh3d(meshes.add(Sphere::new(r))), MeshMaterial3d(mats.leaves.clone()), Transform::from_xyz(x, h + 2.1 + layer as f32 * 1.45, z).with_scale(Vec3::new(1.0, 1.12, 1.0))));
        }
    }

    // Pedras, troncos caídos e pequenos detalhes de cenário.
    for (i, (x,z)) in [(-15.,4.),(13.,8.),(-8.,-8.),(21.,-4.),(-28.,-1.),(5.,-31.),(34.,8.),(-5.,18.)].into_iter().enumerate() {
        commands.spawn((Mesh3d(meshes.add(Sphere::new(1.4 + (i % 3) as f32 * 0.35))), MeshMaterial3d(mats.stone.clone()), Transform::from_xyz(x, 2.2, z).with_scale(Vec3::new(1.3,0.75,1.0)).with_rotation(Quat::from_rotation_y(i as f32))));
    }

    // Abrigo de madeira.
    commands.spawn((Mesh3d(meshes.add(Cuboid::new(8.0, 0.45, 6.0))), MeshMaterial3d(mats.wood.clone()), Transform::from_xyz(9.0, 3.8, 12.0)));
    for (x,z) in [(5.,9.),(13.,9.),(5.,15.),(13.,15.)] {
        commands.spawn((Mesh3d(meshes.add(Cuboid::new(0.42, 5.5, 0.42))), MeshMaterial3d(mats.bark.clone()), Transform::from_xyz(x, 3.0, z)));
    }
    commands.spawn((Mesh3d(meshes.add(Cuboid::new(9.0, 0.35, 7.0))), MeshMaterial3d(mats.wood.clone()), Transform::from_xyz(9.0, 6.5, 12.0).with_rotation(Quat::from_rotation_x(0.08))));

    // Fogueira e luz quente.
    commands.spawn((Mesh3d(meshes.add(Cylinder::new(1.15, 0.35))), MeshMaterial3d(mats.stone.clone()), Transform::from_xyz(-4.0, 2.0, 3.0)));
    commands.spawn((Mesh3d(meshes.add(Cone::new(0.85, 2.8))), MeshMaterial3d(mats.fire.clone()), Transform::from_xyz(-4.0, 3.5, 3.0)));
    commands.spawn((PointLight { intensity: 1_900_000.0, range: 24.0, color: Color::srgb(1.0, 0.34, 0.10), shadow_maps_enabled: true, ..default() }, Transform::from_xyz(-4.0, 5.0, 3.0)));

    // Personagem.
    commands.spawn((Mesh3d(meshes.add(Capsule3d::new(0.65, 1.4))), MeshMaterial3d(materials.add(Color::srgb(0.72, 0.36, 0.19))), Transform::from_xyz(0.0, 3.0, 0.0), Player));

    commands.spawn((Camera3d::default(), Transform::from_xyz(0.0, 13.0, 20.0).looking_at(Vec3::new(0.0, 2.5, 0.0), Vec3::Y), FollowCamera));

    // Iluminação ambiente suave.
    commands.insert_resource(GlobalAmbientLight { color: Color::srgb(0.72, 0.82, 1.0), brightness: 280.0, ..default() });
}

fn player_movement(
    time: Res<Time>,
    keys: Res<ButtonInput<KeyCode>>,
    buttons: Query<(&Interaction, &GameButton)>,
    mut state: ResMut<GameState>,
    mut player: Query<&mut Transform, With<Player>>,
) {
    let Ok(mut transform) = player.single_mut() else { return; };
    let mut direction = Vec3::ZERO;
    let mut mobile = Vec3::ZERO;
    let mut gather_pressed = false;
    let mut build_pressed = false;
    for (interaction, button) in &buttons {
        if *interaction == Interaction::Pressed {
            match button {
                GameButton::Forward => mobile.z -= 1.0,
                GameButton::Back => mobile.z += 1.0,
                GameButton::Left => mobile.x -= 1.0,
                GameButton::Right => mobile.x += 1.0,
                GameButton::Gather => gather_pressed = true,
                GameButton::Build => build_pressed = true,
            }
        }
    }
    direction += mobile;
    if build_pressed { /* handled by build system */ }
    let _ = (gather_pressed, &mut state);
    if keys.pressed(KeyCode::KeyW) || keys.pressed(KeyCode::ArrowUp) { direction.z -= 1.0; }
    if keys.pressed(KeyCode::KeyS) || keys.pressed(KeyCode::ArrowDown) { direction.z += 1.0; }
    if keys.pressed(KeyCode::KeyA) || keys.pressed(KeyCode::ArrowLeft) { direction.x -= 1.0; }
    if keys.pressed(KeyCode::KeyD) || keys.pressed(KeyCode::ArrowRight) { direction.x += 1.0; }
    if direction.length_squared() > 0.0 {
        let direction = direction.normalize();
        transform.translation += direction * 9.0 * time.delta_secs();
        transform.rotation = Quat::from_rotation_y(direction.x.atan2(-direction.z));
    }
    transform.translation.x = transform.translation.x.clamp(-58.0, 58.0);
    transform.translation.z = transform.translation.z.clamp(-58.0, 58.0);
}

fn camera_follow(
    time: Res<Time>,
    player: Query<&Transform, (With<Player>, Without<FollowCamera>)>,
    mut camera: Query<&mut Transform, (With<FollowCamera>, Without<Player>)>,
) {
    let (Ok(target), Ok(mut cam)) = (player.single(), camera.single_mut()) else { return; };
    let desired = target.translation + Vec3::new(0.0, 12.0, 18.0);
    cam.translation = cam.translation.lerp(desired, 1.0 - (-5.0 * time.delta_secs()).exp());
    cam.look_at(target.translation + Vec3::Y * 2.0, Vec3::Y);
}

fn animate_fire(time: Res<Time>, mut fire: Query<&mut Transform, (With<Mesh3d>, Without<Player>)>) {
    let _ = (&time, &mut fire);
}
